package io.github.yasmramos.tailwindfx.core;

import io.github.yasmramos.tailwindfx.metrics.TailwindFXMetrics;
import io.github.yasmramos.tailwindfx.style.StyleToken;
import io.github.yasmramos.tailwindfx.theme.ThemeConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * JitCompiler — Orchestrator that converts Tailwind tokens into -fx-* inline properties.
 *
 * <p>Delegates resolution and mapping to StyleResolver and CssPropertyMapper. Only handles cache,
 * logging, and metrics.
 *
 * <p>Input: "p-4" → "-fx-padding: 16px;" Input: "bg-blue-500/80" → "-fx-background-color:
 * rgba(59,130,246,0.80);" Input: "w-[320px]" → "-fx-pref-width: 320px;" Input: "-translate-x-4" →
 * "-fx-translate-x: -16px;"
 *
 * <p>Cache: compiled tokens are stored in a thread-safe LruCache with automatic eviction.
 * Compiling "p-4" 1000 times costs the same as compiling it once.
 *
 * <p>Unknown tokens — smart heuristic: If the token looks like a JIT utility (has numbers, /, [) →
 * WARN in console If it looks like an intentional CSS class (btn-primary, card) → silent, added as
 * class Debug mode: JitCompiler.setDebug(true) → log ALL tokens
 *
 * <p>Special modifiers:
 *
 * <ul>
 *   <li><code>!</code> suffix: Marks property as important (e.g., "p-4!" → padding with !important
 *       flag)
 *   <li><code>md:</code>, <code>lg:</code> prefixes: Responsive breakpoints (requires manual
 *       handling)
 *   <li><code>dark:</code> prefix: Dark mode variant (requires dark mode enabled)
 * </ul>
 */
public final class JitCompiler {

  private static final Logger LOG = Logger.getLogger("TailwindFX.JIT");

  // Gradient token constants
  private static final String GRADIENT_PREFIX = "bg-gradient-to-";
  private static final String FROM_PREFIX = "from-";
  private static final String VIA_PREFIX = "via-";
  private static final String TO_PREFIX = "to-";

  // Special modifier suffixes and prefixes
  /** Suffix for !important modifier (e.g., "p-4!" → important padding). */
  private static final String IMPORTANT_SUFFIX = "!";

  /** Prefix for dark mode variant (e.g., "dark:bg-gray-800"). */
  private static final String DARK_PREFIX = "dark:";

  private final StyleResolver resolver;
  private final CssPropertyMapper propertyMapper;

  /** The theme configuration this instance compiles against (used as cache discriminator). */
  private final ThemeConfig themeConfig;

  // Global cache: raw token → compiled result
  // Thread-safe LRU cache with bounded size — prevents unbounded growth in long-running apps
  /** Maximum number of compiled tokens to keep in the cache. */
  static final int MAX_CACHE_SIZE = 2_000;

  /**
   * Thread-safe LRU cache implementation with automatic eviction.
   *
   * <p>Why 2000? A typical large app uses ~300-500 unique utility tokens. 2000 gives 4× headroom
   * for JIT-compiled arbitrary values while keeping the cache under ~400KB in the worst case.
   */
  private static final LruCache<String, CompileResult> CACHE =
      new LruCache<>(MAX_CACHE_SIZE);

  // Debug mode: logs every processed token
  private static volatile boolean DEBUG = false;

  // Singleton instance for static compile() method
  private static final JitCompiler INSTANCE = new JitCompiler();

  public JitCompiler() {
    this(ThemeConfig.defaultConfig());
  }

  public JitCompiler(ThemeConfig themeConfig) {
    this.themeConfig = themeConfig;
    this.resolver = new StyleResolver(themeConfig);
    this.propertyMapper = new CssPropertyMapper(themeConfig);
  }

  public static void setDebug(boolean enabled) {
    DEBUG = enabled;
  }

  public static boolean isDebug() {
    return DEBUG;
  }

  // Compilation result
  public record CompileResult(
      String inlineStyle, // -fx-* properties ready for setStyle()
      String cssClass, // CSS class to add via getStyleClass() (may be null)
      boolean isKnown, // false if it was an unknown token
      boolean isDarkMode // true if this is a dark mode variant (e.g., "dark:bg-gray-800")
      ) {

    /** Creates a CompileResult without dark mode flag (defaults to false). */
    public CompileResult(String inlineStyle, String cssClass, boolean isKnown) {
      this(inlineStyle, cssClass, isKnown, false);
    }

    public static CompileResult inline(String style) {
      return new CompileResult(style, null, true);
    }

    public static CompileResult cssClass(String cls) {
      return new CompileResult(null, cls, true);
    }

    public static CompileResult unknown(String token) {
      return new CompileResult(null, token, false);
    }

    public boolean hasInlineStyle() {
      return inlineStyle != null && !inlineStyle.isBlank();
    }

    public boolean hasCssClass() {
      return cssClass != null && !cssClass.isBlank();
    }
  }

  // Public API
  /**
   * Compiles a single token. Handles special modifiers like !important and dark mode. Uses
   * thread-safe LRU cache: compiling the same token N times costs the same as 1.
   *
   * <p>Special modifiers:
   *
   * <ul>
   *   <li><code>!</code> suffix: Marks property as important (e.g., "p-4!" → adds !important flag)
   *   <li><code>dark:</code> prefix: Dark mode variant (requires manual handling in application)
   * </ul>
   *
   * @param token the token to compile
   * @return the compiled result with inline style and/or CSS class
   * @throws IllegalArgumentException if token is null
   */
  public static CompileResult compile(String token) {
    if (token == null) {
      throw new IllegalArgumentException("JitCompiler.compile: token cannot be null");
    }
    if (token.isBlank()) {
      return CompileResult.unknown(token);
    }

    // Extract modifiers before caching
    boolean isImportant = false;
    boolean isDarkMode = false;
    String baseToken = token.trim();

    // Check for !important suffix
    if (baseToken.endsWith(IMPORTANT_SUFFIX)) {
      isImportant = true;
      baseToken = baseToken.substring(0, baseToken.length() - 1);
    }

    // Check for dark: prefix
    if (baseToken.startsWith(DARK_PREFIX)) {
      isDarkMode = true;
      baseToken = baseToken.substring(DARK_PREFIX.length());
    }

    // Create cache key including modifiers
    String cacheKey = token.trim();

    // Thread-safe cache read
    CompileResult result = CACHE.get(cacheKey);
    if (result != null) {
      TailwindFXMetrics.instance().recordCacheHit();
      return result;
    }

    // Cache miss - compile the token
    long t0 = System.nanoTime();
    result = INSTANCE.doCompile(baseToken);
    TailwindFXMetrics.instance().recordCompilation(System.nanoTime() - t0);

    // Apply modifiers if needed
    if (isImportant && result.hasInlineStyle()) {
      // JavaFX inline styles have no notion of !important, so the flag is intentionally
      // ignored here: the token is compiled exactly as if the '!' suffix were absent.
      // Nothing is stored or marked on the result — we only warn once per compilation
      // (the CACHE below prevents repeated warnings for the same token). If external-CSS
      // export ever needs it, the original token (with '!') is the source of truth.
      LOG.warning(
          "TailwindFX: !important modifier is not supported in JavaFX inline styles. "
              + "Token '"
              + token
              + "' will be compiled without !important.");
    }

    if (isDarkMode) {
      // Mark as dark mode variant - this requires manual handling
      // The result should be applied only when dark mode is active
      // For now, we just compile normally but could add metadata
      result =
          new CompileResult(
              result.inlineStyle(), result.cssClass(), result.isKnown(), true /* isDarkMode */);
    }

    // Thread-safe put with atomic operation
    CompileResult existing = CACHE.putIfAbsent(cacheKey, result);
    if (existing != null) {
      // Another thread compiled it first, use their result
      TailwindFXMetrics.instance().recordCacheHit();
      return existing;
    }

    TailwindFXMetrics.instance().recordCacheMiss();
    return result;
  }

  /**
   * Compiles a single token using <em>this instance's</em> {@link ThemeConfig} resolver and
   * property mapper, honoring the same modifier rules as {@link #compile(String)} ('!' suffix and
   * 'dark:' prefix).
   *
   * <p>Results are cached in the shared LRU cache under a theme-discriminated key (the identity
   * hash of this compiler's {@code ThemeConfig}), so two compilers built from different themes
   * never observe each other's cached output for the same token. Compilers that share the same
   * {@code ThemeConfig} instance intentionally share cache entries.
   *
   * @param token the raw token (may include modifiers), e.g. {@code "dark:bg-gray-800"} or {@code
   *     "p-4!"}
   * @return the compiled result with inline style and/or CSS class
   * @throws IllegalArgumentException if token is null
   */
  public CompileResult compileToken(String token) {
    if (token == null) {
      throw new IllegalArgumentException("JitCompiler.compileToken: token cannot be null");
    }
    if (token.isBlank()) {
      return CompileResult.unknown(token);
    }

    // Extract modifiers before caching (same semantics as the static compile()).
    boolean isImportant = false;
    boolean isDarkMode = false;
    String baseToken = token.trim();

    if (baseToken.endsWith(IMPORTANT_SUFFIX)) {
      isImportant = true;
      baseToken = baseToken.substring(0, baseToken.length() - 1);
    }
    if (baseToken.startsWith(DARK_PREFIX)) {
      isDarkMode = true;
      baseToken = baseToken.substring(DARK_PREFIX.length());
    }

    // Theme discriminator: System.identityHashCode distinguishes ThemeConfig instances
    // (ThemeConfig does not implement equals/hashCode, so identity is the right granularity).
    String cacheKey =
        Integer.toHexString(System.identityHashCode(themeConfig)) + ":" + token.trim();

    CompileResult result = CACHE.get(cacheKey);
    if (result != null) {
      TailwindFXMetrics.instance().recordCacheHit();
      return result;
    }

    long t0 = System.nanoTime();
    result = doCompile(baseToken);
    TailwindFXMetrics.instance().recordCompilation(System.nanoTime() - t0);

    if (isImportant && result.hasInlineStyle()) {
      // Same policy as compile(): JavaFX inline styles have no !important, the flag is ignored.
      LOG.warning(
          "TailwindFX: !important modifier is not supported in JavaFX inline styles. "
              + "Token '"
              + token
              + "' will be compiled without !important.");
    }

    if (isDarkMode) {
      result =
          new CompileResult(
              result.inlineStyle(), result.cssClass(), result.isKnown(), true /* isDarkMode */);
    }

    CompileResult existing = CACHE.putIfAbsent(cacheKey, result);
    if (existing != null) {
      TailwindFXMetrics.instance().recordCacheHit();
      return existing;
    }

    TailwindFXMetrics.instance().recordCacheMiss();
    return result;
  }

  /**
   * Compiles multiple tokens and returns the combined inline style and the list of CSS classes to
   * add.
   */
  public static BatchResult compileBatch(String... tokens) {
    if (tokens == null || tokens.length == 0) {
      return new BatchResult("", new ArrayList<>(), false, false);
    }

    StringBuilder inlineStyle = new StringBuilder();
    String[] paddingInsets = {"0px", "0px", "0px", "0px"};
    boolean hasPadding = false;
    RingBorder ring = null;
    List<String> cssClasses = new ArrayList<>();
    boolean hasDarkMode = false;
    boolean hasImportant = false;

    // Delegate gradient processing to GradientProcessor
    GradientProcessor.GradientResult gradientResult =
        GradientProcessor.processGradientTokens(tokens);

    if (gradientResult.isGradient() && gradientResult.inlineStyle() != null) {
      inlineStyle.append(gradientResult.inlineStyle()).append(" ");
    }

    // Process non-gradient tokens normally
    for (String token : tokens) {
      if (token == null || token.isBlank()) {
        continue;
      }
      for (String t : token.split("\\s+")) {
        if (t == null || t.isBlank()) {
          continue;
        }

        // Skip gradient tokens as they were already processed
        if (GradientProcessor.isGradientToken(t)) {
          continue;
        }

        // Container queries are applied at runtime by VariantManager; compiling them would only
        // register a style class that has no rule, and "@container" is not valid inline CSS.
        if (ContainerQueryProcessor.isContainerQuery(t)) {
          continue;
        }

        // Handle modifiers (!important, dark mode)
        String cleanToken = t;

        // Check for !important
        if (t.endsWith("!")) {
          hasImportant = true;
          cleanToken = cleanToken.substring(0, t.length() - 1);
          LOG.warning(() -> "JavaFX does not support !important in inline styles. Token: " + t);
        }

        // Check for dark mode: remember the variant but DO NOT strip the prefix here.
        // compile() already understands "dark:" (sets CompileResult.isDarkMode and keeps a
        // dedicated cache entry per full token), so passing the prefixed token preserves the
        // dark flag on the per-token result instead of losing it via manual stripping.
        boolean isDarkVariant = cleanToken.startsWith(DARK_PREFIX);
        if (isDarkVariant) {
          hasDarkMode = true;
        }

        CompileResult result = compile(cleanToken);

        // Specialized processors own utilities whose effect cannot be reproduced by a stylesheet
        // class (ring, aspect-ratio, scroll-snap, container-query, transition). They must run
        // whenever the generic compiler did not already emit inline CSS: some of these tokens
        // (e.g. "ring-2", "ring-blue-500") resolve to a cssClass that has no matching rule, so
        // gating on !result.isKnown() alone left them as silent no-ops.
        String specializedToken = cleanToken;
        if (specializedToken.startsWith(DARK_PREFIX)) {
          specializedToken = specializedToken.substring(DARK_PREFIX.length());
        }
        String specializedStyle =
            result.hasInlineStyle() ? null : processSpecializedToken(specializedToken);

        if (result.hasInlineStyle()) {
          if (mergePadding(cleanToken, result.inlineStyle(), paddingInsets)) {
          hasPadding = true;
        } else {
          inlineStyle.append(result.inlineStyle()).append(" ");
        }
          if (result.hasCssClass()) {
            cssClasses.add(result.cssClass());
          }
        } else if (specializedStyle != null) {
          if (RingProcessor.isRingToken(specializedToken)
              && specializedStyle.contains("-fx-border-")) {
            ring = mergeRing(ring, specializedStyle);
          } else {
            // Specialized output wins; do not also register the dead fallback class.
            inlineStyle.append(specializedStyle).append(" ");
          }
        } else {
          if (result.hasCssClass()) {
            cssClasses.add(result.cssClass());
          }
          boolean isGradientRelated = GradientProcessor.isGradientToken(t);
          if (!result.isKnown() && TokenRegistry.requiresJitCompilation(t) && !isGradientRelated) {
            LOG.warning(
                "TailwindFX JIT: unknown token '"
                    + t
                    + "' (looks like a JIT utility but was not recognized)");
          } else if (DEBUG) {
            LOG.info("TailwindFX JIT: '" + t + "' → CSS class (fallback to stylesheet)");
          }
        }
      }
    }

    if (hasPadding) {
      inlineStyle.append("-fx-padding: " + String.join(" ", paddingInsets) + "; ");
    }
    if (ring != null) {
      if (ring.color != null) {
        inlineStyle.append("-fx-border-color: ").append(ring.color).append("; ");
      }
      if (ring.width != null) {
        inlineStyle.append("-fx-border-width: ").append(ring.width).append("; ");
      }
      if (ring.solid) {
        inlineStyle.append("-fx-border-style: solid; ");
      }
    }
    return new BatchResult(inlineStyle.toString().trim(), cssClasses, hasDarkMode, hasImportant);
  }

  /** Border declarations collected from the ring tokens of a batch. */
  private static final class RingBorder {
    private String color;
    private String width;
    private boolean solid;
  }

  /**
   * Folds the border declarations of a ring token into {@code current}.
   *
   * <p>A ring colour token carries the default width with it, so appending tokens in order let that
   * default overwrite an explicit {@code ring-<n>} compiled earlier. The explicit width now always
   * wins and the colour's width is only used as the fallback, which makes the result independent of
   * token order.
   */
  private static RingBorder mergeRing(RingBorder current, String style) {
    RingBorder merged = current != null ? current : new RingBorder();
    String color = declaration(style, "-fx-border-color:");
    String width = declaration(style, "-fx-border-width:");
    if (color != null) {
      merged.color = color;
      if (merged.width == null) {
        merged.width = width;
      }
    } else if (width != null) {
      merged.width = width;
      merged.solid = style.contains("-fx-border-style: solid");
    }
    return merged;
  }

  /** Returns the value of {@code property} in a {@code prop: value; ...} style, or null. */
  private static String declaration(String style, String property) {
    for (String part : style.split(";")) {
      String candidate = part.trim();
      if (candidate.startsWith(property)) {
        return candidate.substring(property.length()).trim();
      }
    }
    return null;
  }

  private static boolean mergePadding(String token, String style, String[] paddingInsets) {
    if (token.contains(":") || !style.startsWith("-fx-padding:")) {
      return false;
    }
    String prefix = token.split("-", 2)[0];
    int[] sides =
        switch (prefix) {
          case "p" -> new int[] {0, 1, 2, 3};
          case "px" -> new int[] {1, 3};
          case "py" -> new int[] {0, 2};
          case "pt" -> new int[] {0};
          case "pr" -> new int[] {1};
          case "pb" -> new int[] {2};
          case "pl" -> new int[] {3};
          default -> null;
        };
    if (sides == null) {
      return false;
    }
    String values = style.substring("-fx-padding:".length()).trim();
    if (values.endsWith(";")) {
      values = values.substring(0, values.length() - 1).trim();
    }
    String[] parts = values.split("\\s+");
    if (parts.length != 1 && parts.length != 4) {
      return false;
    }
    for (int side : sides) {
      paddingInsets[side] = parts.length == 1 ? parts[0] : parts[side];
    }
    return true;
  }

  /**
   * Delegates token processing to specialized processors (Ring, AspectRatio, ScrollSnap,
   * ContainerQuery, Transition, etc.).
   */
  private static String processSpecializedToken(String token) {
    // Ring Utilities
    if (RingProcessor.isRingToken(token)) {
      return RingProcessor.processRingToken(StyleToken.parse(token));
    }

    // Aspect Ratio Utilities
    if (AspectRatioProcessor.isAspectRatioToken(token)) {
      return AspectRatioProcessor.processAspectRatio(token);
    }

    // Scroll Snap Utilities
    if (ScrollSnapProcessor.isScrollSnapToken(token)) {
      return ScrollSnapProcessor.processScrollSnap(token);
    }

    // Container queries have no inline-CSS equivalent: JavaFX ignores "@container", so emitting it
    // produced a plausible-looking declaration that never applied. They are bound to the container
    // width at runtime instead (VariantManager.bindContainerVariant).
    if (ContainerQueryProcessor.isContainerQuery(token)) {
      return null;
    }

    // Transition and Animation Utilities
    if (TransitionProcessor.isTransitionToken(token)) {
      TransitionProcessor.TransitionResult result = TransitionProcessor.processTransition(token);
      return result != null ? result.inlineStyle() : null;
    }

    // Arbitrary properties [...:...] are not handled by the specialized processors above.
    // Returning null here lets compileBatch fall through to its unknown-token heuristic:
    // tokens that *look* like JIT utilities (contain numbers, '/', '[') are logged as a
    // warning; everything else silently degrades to a CSS class for stylesheet processing.
    if (token.startsWith("[") && token.endsWith("]")) {
      return null;
    }

    return null;
  }

  public record BatchResult(
      String inlineStyle, List<String> cssClasses, boolean hasDarkMode, boolean hasImportant) {

    public boolean hasInlineStyle() {
      return !inlineStyle.isBlank();
    }

    public boolean success() {
      return hasInlineStyle() || !cssClasses.isEmpty();
    }
  }

  /**
   * Clears the JIT compilation cache. Call when the application's utility class set changes
   * significantly (e.g., after a major theme reconfiguration). The cache is automatically bounded
   * by LRU eviction, so explicit clearing is rarely needed.
   */
  public static void clearCache() {
    CACHE.clear();
  }

  /**
   * Returns the current number of entries in the cache.
   *
   * @return the current cache size
   */
  public static int cacheSize() {
    return CACHE.size();
  }

  /**
   * Returns statistics about the cache state.
   *
   * @return a CacheStats record with current metrics
   */
  public static LruCache.CacheStats getCacheStats() {
    return CACHE.getStats();
  }

  // Main compilation — delegates to StyleResolver and CssPropertyMapper
  private CompileResult doCompile(String raw) {
    // Gradient utilities are resolved by GradientProcessor, which builds the complete
    // -fx-background-color: linear-gradient(...) declaration. Handled here (rather than in
    // compile()) so gradient tokens share the LRU cache and the compilation metrics with
    // every other token instead of bypassing both.
    if (GradientProcessor.isGradientToken(raw)) {
      GradientProcessor.GradientResult gradient =
          GradientProcessor.processGradientTokens(new String[] {raw});
      if (gradient.hasInlineStyle()) {
        return CompileResult.inline(gradient.inlineStyle());
      }
      // A gradient token without a usable color (e.g. "bg-gradient-to-r" alone) has no inline
      // representation; fall back to the CSS class so the stylesheet can resolve it.
      return CompileResult.cssClass(raw);
    }

    StyleToken t = StyleToken.parse(raw);

    // Delegate resolution to StyleResolver
    String resolvedValue = resolver.resolve(t);
    if (resolvedValue == null) {
      return CompileResult.unknown(raw);
    }

    // Delegate property mapping to CssPropertyMapper
    String style = propertyMapper.map(t, resolvedValue);

    if (style == null || style.isBlank()) {
      return CompileResult.cssClass(t.raw);
    }
    return CompileResult.inline(style);
  }

  // Legacy static methods REMOVED - all logic is now in StyleResolver and CssPropertyMapper
  // compileScale, compileColor, compileArbitrary, compileNamed have been removed
  // Deprecated gradient helpers resolveGradientColor/buildGradient have been removed;
  // use GradientProcessor.processGradientTokens(String[]) instead.
}
