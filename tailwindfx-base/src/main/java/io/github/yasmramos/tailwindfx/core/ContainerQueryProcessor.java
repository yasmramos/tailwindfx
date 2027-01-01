package io.github.yasmramos.tailwindfx.core;

import io.github.yasmramos.tailwindfx.theme.ThemeConfig;
import java.util.Locale;
import java.util.Map;

/**
 * ContainerQueryProcessor - Handles container query utilities for Tailwind CSS v4 compatibility.
 *
 * <p>Container queries allow styling elements based on the size of their container rather than the
 * viewport. This processor detects and handles container-related tokens.
 *
 * <p>Supported tokens:
 *
 * <ul>
 *   <li>{@code @[<breakpoint>]} - Container query breakpoints
 *   <li>{@code @min-*} - Minimum container size queries
 *   <li>{@code @max-*} - Maximum container size queries
 * </ul>
 *
 * <p>Note: JavaFX does not natively support container queries. This processor provides detection
 * and logging for future implementation or CSS export scenarios.
 *
 * @author yasmramos
 * @since 1.0.0
 */
public class ContainerQueryProcessor {

  private static final String CONTAINER_QUERY_PREFIX = "@";
  private static final String MIN_PREFIX = "@min-";
  private static final String MAX_PREFIX = "@max-";

  /**
   * Centralized breakpoints from ThemeConfig (matching Tailwind CSS v4). sm: 640px, md: 768px, lg:
   * 1024px, xl: 1280px, 2xl: 1536px Using ConcurrentHashMap to allow dynamic additions while
   * maintaining thread safety.
   */
  private static final Map<String, Integer> BREAKPOINTS =
      new java.util.concurrent.ConcurrentHashMap<>(ThemeConfig.defaultConfig().breakpoints());

  /**
   * Result of processing a container query token.
   *
   * @param isContainerQuery whether the token is a container query
   * @param queryType the type of query (MIN, MAX, BREAKPOINT)
   * @param value the raw query value: a breakpoint name, an explicit size or a number
   * @param cssEquivalent equivalent CSS container query syntax (for export), or {@code null} when
   *     the value cannot be resolved to a width
   * @param minWidth the resolved minimum width in pixels, or {@code null} for {@code @max-*} and
   *     unresolvable values
   * @param maxWidth the resolved maximum width in pixels, or {@code null} for {@code @min-*} and
   *     unresolvable values
   * @param utility the utility that follows the query in {@code @min-lg:text-xl}, or {@code null}
   */
  public record ContainerQueryResult(
      boolean isContainerQuery,
      QueryType queryType,
      String value,
      String cssEquivalent,
      Integer minWidth,
      Integer maxWidth,
      String utility) {

    /** Whether the query resolved to a width and therefore has a usable condition. */
    public boolean isResolved() {
      return cssEquivalent != null;
    }
  }

  /** Types of container queries supported. */
  public enum QueryType {
    MIN, // @min-*
    MAX, // @max-*
    BREAKPOINT, // @[breakpoint]
    UNKNOWN
  }

  /**
   * Checks if a token is a container query.
   *
   * @param token the token to check
   * @return true if the token is a container query, false otherwise
   */
  public static boolean isContainerQuery(String token) {
    if (token == null || token.isEmpty()) {
      return false;
    }
    return token.startsWith(CONTAINER_QUERY_PREFIX);
  }

  /**
   * Processes a container query token and returns detailed information.
   *
   * <p>The token may carry the utility it guards, as in {@code @min-lg:text-xl}; the utility is
   * returned separately and never takes part in the size resolution. Breakpoint names resolve
   * through {@link #getBreakpoints()}, everything else must be an explicit size ({@code 640px},
   * {@code 40rem}, {@code 640}).
   *
   * @param token the container query token to process
   * @return a ContainerQueryResult with processing details; its {@code cssEquivalent} is {@code
   *     null} when the size cannot be resolved, so a typo cannot silently produce a query that
   *     matches every container
   */
  public static ContainerQueryResult processContainerQuery(String token) {
    if (!isContainerQuery(token)) {
      return new ContainerQueryResult(false, QueryType.UNKNOWN, null, null, null, null, null);
    }

    String query = token;
    String utility = null;
    int colon = topLevelColon(token);
    if (colon > 0) {
      query = token.substring(0, colon);
      utility = token.substring(colon + 1);
    }

    if (query.startsWith(MIN_PREFIX)) {
      return sized(query.substring(MIN_PREFIX.length()), QueryType.MIN, utility);
    }

    if (query.startsWith(MAX_PREFIX)) {
      return sized(query.substring(MAX_PREFIX.length()), QueryType.MAX, utility);
    }

    // Handle @[breakpoint] queries (token already starts with @)
    if (query.length() > 2 && query.charAt(1) == '[' && query.endsWith("]")) {
      return sized(query.substring(2, query.length() - 1), QueryType.BREAKPOINT, utility);
    }

    // Unknown container query format
    return new ContainerQueryResult(true, QueryType.UNKNOWN, query, null, null, null, utility);
  }

  private static ContainerQueryResult sized(String value, QueryType type, String utility) {
    Integer pixels = resolveSize(value);
    if (pixels == null) {
      return new ContainerQueryResult(true, type, value, null, null, null, utility);
    }
    String css =
        String.format(
            Locale.ROOT,
            type == QueryType.MAX ? "@container (max-width: %dpx)" : "@container (min-width: %dpx)",
            pixels);
    boolean max = type == QueryType.MAX;
    return new ContainerQueryResult(
        true, type, value, css, max ? null : pixels, max ? pixels : null, utility);
  }

  /**
   * Resolves a breakpoint name or an explicit size to pixels.
   *
   * @param value a breakpoint name ({@code lg}), an explicit size ({@code 640px}, {@code 40rem},
   *     {@code 640}) or {@code null}
   * @return the width in pixels, or {@code null} when the value cannot be resolved
   */
  public static Integer resolveSize(String value) {
    if (value == null || value.isEmpty()) {
      return null;
    }
    Integer breakpoint = BREAKPOINTS.get(value);
    if (breakpoint != null) {
      return breakpoint;
    }
    int pixels = parseSizeValue(value);
    return pixels < 0 ? null : pixels;
  }

  /** Returns the index of the first {@code :} outside square brackets, or -1 when there is none. */
  private static int topLevelColon(String token) {
    int depth = 0;
    for (int i = 0; i < token.length(); i++) {
      char c = token.charAt(i);
      if (c == '[') {
        depth++;
      } else if (c == ']') {
        if (depth > 0) {
          depth--;
        }
      } else if (c == ':' && depth == 0) {
        return i;
      }
    }
    return -1;
  }

  /**
   * Parses a size value string into pixels.
   *
   * @param value the size value string (e.g., "320", "20rem", "50%")
   * @return the size in pixels, or -1 when the value is not a size this processor understands
   */
  private static int parseSizeValue(String value) {
    if (value == null || value.isEmpty()) {
      return -1;
    }

    // Handle pixel values
    if (value.endsWith("px")) {
      try {
        return Integer.parseInt(value.substring(0, value.length() - 2));
      } catch (NumberFormatException e) {
        return -1;
      }
    }

    // Handle rem values (1rem = 16px by default)
    if (value.endsWith("rem")) {
      try {
        double rems = Double.parseDouble(value.substring(0, value.length() - 3));
        return (int) Math.round(rems * 16);
      } catch (NumberFormatException e) {
        return -1;
      }
    }

    // Handle em values (1em = 16px by default)
    if (value.endsWith("em")) {
      try {
        double ems = Double.parseDouble(value.substring(0, value.length() - 2));
        return (int) Math.round(ems * 16);
      } catch (NumberFormatException e) {
        return -1;
      }
    }

    // Try parsing as plain number (assumes pixels)
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /**
   * Gets the standard breakpoints map.
   *
   * @return unmodifiable map of breakpoint names to pixel values
   */
  public static Map<String, Integer> getBreakpoints() {
    return Map.copyOf(BREAKPOINTS);
  }

  /**
   * Adds a custom breakpoint.
   *
   * @param name the breakpoint name
   * @param pixels the breakpoint width in pixels
   */
  public static void addBreakpoint(String name, int pixels) {
    BREAKPOINTS.put(name, pixels);
  }

  /**
   * Removes a custom breakpoint.
   *
   * @param name the breakpoint name to remove
   * @return the previous value associated with the name, or null if none
   */
  public static Integer removeBreakpoint(String name) {
    return BREAKPOINTS.remove(name);
  }
}
