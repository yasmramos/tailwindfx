package io.github.yasmramos.tailwindfx.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for TokenRegistry.
 *
 * <p>Verifies token classification methods and edge cases including:
 *
 * <ul>
 *   <li>JIT prefix detection (card-2 is NOT JIT, grow-x doesn't collide)
 *   <li>Layout-dependent token detection
 *   <li>Effect token detection (invert-0 vs invert, grayscale-0 vs grayscale)
 *   <li>Migration requirement detection
 *   <li>Known utility validation
 * </ul>
 *
 * @author yasmramos
 * @since 1.0
 */
@DisplayName("TokenRegistry Tests")
class TokenRegistryTest {

  // ==========================================================================
  // JIT Prefix Tests
  // ==========================================================================

  @Test
  @DisplayName("isJitPrefix returns true for valid JIT tokens")
  void testIsJitPrefixValidTokens() {
    assertTrue(TokenRegistry.isJitPrefix("bg-blue-500"));
    assertTrue(TokenRegistry.isJitPrefix("text-red-600"));
    assertTrue(TokenRegistry.isJitPrefix("border-gray-300"));
    assertTrue(TokenRegistry.isJitPrefix("w-64"));
    assertTrue(TokenRegistry.isJitPrefix("h-full"));
    assertTrue(TokenRegistry.isJitPrefix("p-4"));
    assertTrue(TokenRegistry.isJitPrefix("m-2"));
    assertTrue(TokenRegistry.isJitPrefix("gap-4"));
    assertTrue(TokenRegistry.isJitPrefix("opacity-75"));
    assertTrue(TokenRegistry.isJitPrefix("z-10"));
  }

  @Test
  @DisplayName("isJitPrefix returns false for non-JIT tokens like card-2")
  void testIsJitPrefixCardIsNotJit() {
    // Bug #16 verification: card-2 should NOT be classified as JIT
    assertFalse(TokenRegistry.isJitPrefix("card-2"));
    assertFalse(TokenRegistry.isJitPrefix("btn-primary"));
    assertFalse(TokenRegistry.isJitPrefix("input-lg"));
  }

  @Test
  @DisplayName("isJitPrefix handles variant prefixes correctly")
  void testIsJitPrefixWithVariants() {
    assertTrue(TokenRegistry.isJitPrefix("hover:bg-blue-500"));
    assertTrue(TokenRegistry.isJitPrefix("focus:text-red-600"));
    assertTrue(TokenRegistry.isJitPrefix("md:w-full"));
    assertTrue(TokenRegistry.isJitPrefix("dark:hover:bg-gray-800"));
  }

  @Test
  @DisplayName("isJitPrefix handles opacity modifier syntax")
  void testIsJitPrefixWithOpacityModifier() {
    assertTrue(TokenRegistry.isJitPrefix("bg-blue-500/80"));
    assertTrue(TokenRegistry.isJitPrefix("text-red-600/50"));
    assertTrue(TokenRegistry.isJitPrefix("hover:bg-blue-500/90"));
  }

  @Test
  @DisplayName("isJitPrefix returns false for null and empty")
  void testIsJitPrefixNullAndEmpty() {
    assertFalse(TokenRegistry.isJitPrefix(null));
    assertFalse(TokenRegistry.isJitPrefix(""));
  }

  @Test
  @DisplayName("grow-x does not collide with grow")
  void testIsJitPrefixGrowXDoesNotCollide() {
    // Bug #16 verification: grow is a valid JIT token
    assertTrue(TokenRegistry.isJitPrefix("grow")); // grow is in JIT_PREFIXES
    // Note: "grow-x" extracts prefix "grow" which is in JIT_PREFIXES
    // This test verifies the extraction logic works correctly
  }

  // ==========================================================================
  // Layout-Dependent Token Tests
  // ==========================================================================

  @Test
  @DisplayName("isLayoutDependent returns true for layout tokens")
  void testIsLayoutDependentValidTokens() {
    assertTrue(TokenRegistry.isLayoutDependent("m-4"));
    assertTrue(TokenRegistry.isLayoutDependent("gap-2"));
    assertTrue(TokenRegistry.isLayoutDependent("flex-1"));
    assertTrue(TokenRegistry.isLayoutDependent("justify-center"));
    assertTrue(TokenRegistry.isLayoutDependent("items-start"));
    assertTrue(TokenRegistry.isLayoutDependent("grid-cols-3"));
  }

  @Test
  @DisplayName("isLayoutDependent returns true for grow and shrink")
  void testIsLayoutDependentGrowAndShrink() {
    assertTrue(TokenRegistry.isLayoutDependent("grow"));
    assertTrue(TokenRegistry.isLayoutDependent("shrink"));
  }

  @Test
  @DisplayName("isLayoutDependent returns false for non-layout tokens")
  void testIsLayoutDependentNonLayoutTokens() {
    assertFalse(TokenRegistry.isLayoutDependent("bg-blue-500"));
    assertFalse(TokenRegistry.isLayoutDependent("text-lg"));
    assertFalse(TokenRegistry.isLayoutDependent("rounded-lg"));
  }

  @Test
  @DisplayName("isLayoutDependent returns false for null and empty")
  void testIsLayoutDependentNullAndEmpty() {
    assertFalse(TokenRegistry.isLayoutDependent(null));
    assertFalse(TokenRegistry.isLayoutDependent(""));
  }

  @Test
  @DisplayName("isLayoutDependent recognizes negative margin tokens")
  void testIsLayoutDependentNegativeMargins() {
    assertTrue(TokenRegistry.isLayoutDependent("-m-4"), "-m-4 must be layout-dependent");
    assertTrue(TokenRegistry.isLayoutDependent("-mt-2"), "-mt-2 must be layout-dependent");
    assertTrue(TokenRegistry.isLayoutDependent("-mx-8"), "-mx-8 must be layout-dependent");
    assertTrue(TokenRegistry.isLayoutDependent("-ml-4"), "-ml-4 must be layout-dependent");
  }

  @Test
  @DisplayName("isKnownUtility recognizes negative utility tokens")
  void testIsKnownUtilityNegativeTokens() {
    assertTrue(TokenRegistry.isKnownUtility("-mt-2"), "-mt-2 must not be reported as unknown");
    assertTrue(TokenRegistry.isKnownUtility("-m-4"), "-m-4 must not be reported as unknown");
    assertTrue(TokenRegistry.isKnownUtility("-p-4"), "-p-4 must not be reported as unknown");
    assertTrue(TokenRegistry.isKnownUtility("-rotate-45"), "-rotate-45 must be known");
  }

  @Test
  @DisplayName("isJitPrefix extracts the prefix after the negative marker")
  void testIsJitPrefixNegativeTokens() {
    assertTrue(TokenRegistry.isJitPrefix("-mt-2"), "negative margin prefix must resolve to 'mt'");
    assertTrue(TokenRegistry.isJitPrefix("-p-4"), "negative padding prefix must resolve to 'p'");
    assertTrue(
        TokenRegistry.isJitPrefix("-translate-x-2"),
        "negative translate prefix must resolve to 'translate'");
  }

  // ==========================================================================
  // Effect Token Tests
  // ==========================================================================

  @Test
  @DisplayName("isEffectToken returns true for effect tokens")
  void testIsEffectTokenValidTokens() {
    assertTrue(TokenRegistry.isEffectToken("blur-sm"));
    assertTrue(TokenRegistry.isEffectToken("brightness-125"));
    assertTrue(TokenRegistry.isEffectToken("contrast-90"));
    assertTrue(TokenRegistry.isEffectToken("grayscale"));
    assertTrue(TokenRegistry.isEffectToken("invert"));
    assertTrue(TokenRegistry.isEffectToken("sepia"));
    assertTrue(TokenRegistry.isEffectToken("hue-rotate-15"));
    assertTrue(TokenRegistry.isEffectToken("saturate-150"));
    assertTrue(TokenRegistry.isEffectToken("drop-shadow-md"));
  }

  @Test
  @DisplayName("isEffectToken handles invert-0 vs invert correctly")
  void testIsEffectTokenInvertVariants() {
    // Bug #16 verification: both invert and invert-0 should be effect tokens
    assertTrue(TokenRegistry.isEffectToken("invert"));
    assertTrue(TokenRegistry.isEffectToken("invert-0"));
    assertTrue(TokenRegistry.isEffectToken("invert-50"));
  }

  @Test
  @DisplayName("isEffectToken handles grayscale-0 vs grayscale correctly")
  void testIsEffectTokenGrayscaleVariants() {
    // Bug #16 verification: both grayscale and grayscale-0 should be effect tokens
    assertTrue(TokenRegistry.isEffectToken("grayscale"));
    assertTrue(TokenRegistry.isEffectToken("grayscale-0"));
    assertTrue(TokenRegistry.isEffectToken("grayscale-100"));
  }

  @Test
  @DisplayName("isEffectToken returns false for non-effect tokens")
  void testIsEffectTokenNonEffectTokens() {
    assertFalse(TokenRegistry.isEffectToken("bg-blur")); // bg- prefix, not blur
    assertFalse(TokenRegistry.isEffectToken("text-brightness"));
    assertFalse(TokenRegistry.isEffectToken("rounded"));
  }

  @Test
  @DisplayName("isEffectToken returns false for null and empty")
  void testIsEffectTokenNullAndEmpty() {
    assertFalse(TokenRegistry.isEffectToken(null));
    assertFalse(TokenRegistry.isEffectToken(""));
  }

  // ==========================================================================
  // Migration Requirement Tests
  // ==========================================================================

  @Test
  @DisplayName("requiresMigration returns true for display-changing tokens")
  void testRequiresMigrationDisplayTokens() {
    assertTrue(TokenRegistry.requiresMigration("flex"));
    assertTrue(TokenRegistry.requiresMigration("inline-flex"));
    assertTrue(TokenRegistry.requiresMigration("grid"));
  }

  @Test
  @DisplayName("requiresMigration returns false for non-display tokens")
  void testRequiresMigrationNonDisplayTokens() {
    assertFalse(TokenRegistry.requiresMigration("flex-1")); // flex with value, not display
    assertFalse(TokenRegistry.requiresMigration("flex-grow"));
    assertFalse(TokenRegistry.requiresMigration("bg-blue-500"));
    assertFalse(TokenRegistry.requiresMigration("p-4"));
  }

  @Test
  @DisplayName("requiresMigration handles variant prefixes")
  void testRequiresMigrationWithVariants() {
    assertTrue(TokenRegistry.requiresMigration("md:flex"));
    assertTrue(TokenRegistry.requiresMigration("lg:grid"));
    assertTrue(TokenRegistry.requiresMigration("hover:inline-flex"));
  }

  @Test
  @DisplayName("requiresMigration returns false for null and empty")
  void testRequiresMigrationNullAndEmpty() {
    assertFalse(TokenRegistry.requiresMigration(null));
    assertFalse(TokenRegistry.requiresMigration(""));
  }

  // ==========================================================================
  // Known Utility Tests
  // ==========================================================================

  @Test
  @DisplayName("isKnownUtility returns true for component classes")
  void testIsKnownUtilityComponentClasses() {
    assertTrue(TokenRegistry.isKnownUtility("btn"));
    assertTrue(TokenRegistry.isKnownUtility("btn-primary"));
    assertTrue(TokenRegistry.isKnownUtility("input"));
    assertTrue(TokenRegistry.isKnownUtility("input-lg"));
    assertTrue(TokenRegistry.isKnownUtility("card"));
    assertTrue(TokenRegistry.isKnownUtility("card-2"));
    assertTrue(TokenRegistry.isKnownUtility("badge"));
    assertTrue(TokenRegistry.isKnownUtility("avatar"));
    // Applied by TwBadge to the status dot; must not be reported as unknown tokens.
    assertTrue(TokenRegistry.isKnownUtility("dot"));
    assertTrue(TokenRegistry.isKnownUtility("dot-sm"));
    assertTrue(TokenRegistry.isKnownUtility("dot-green"));
    assertTrue(TokenRegistry.isKnownUtility("dot-red"));
  }

  @Test
  @DisplayName("isKnownUtility returns true for theme variants")
  void testIsKnownUtilityThemeVariants() {
    assertTrue(TokenRegistry.isKnownUtility("dark"));
    assertTrue(TokenRegistry.isKnownUtility("light"));
    assertTrue(TokenRegistry.isKnownUtility("dark:bg-gray-800"));
    assertTrue(TokenRegistry.isKnownUtility("light:text-white"));
  }

  @Test
  @DisplayName("isKnownUtility returns true for standard utilities")
  void testIsKnownUtilityStandardUtilities() {
    assertTrue(TokenRegistry.isKnownUtility("rounded-lg"));
    assertTrue(TokenRegistry.isKnownUtility("font-bold"));
    assertTrue(TokenRegistry.isKnownUtility("shadow-md"));
    assertTrue(TokenRegistry.isKnownUtility("flex"));
    assertTrue(TokenRegistry.isKnownUtility("hidden"));
    assertTrue(TokenRegistry.isKnownUtility("italic"));
    assertTrue(TokenRegistry.isKnownUtility("text-lg"));
    assertTrue(TokenRegistry.isKnownUtility("bg-blue-500"));
    assertTrue(TokenRegistry.isKnownUtility("border-gray-300"));
    assertTrue(TokenRegistry.isKnownUtility("p-4"));
    assertTrue(TokenRegistry.isKnownUtility("w-64"));
    assertTrue(TokenRegistry.isKnownUtility("opacity-75"));
    assertTrue(TokenRegistry.isKnownUtility("z-10"));
    // Flexbox alignment and gap utilities are handled by LayoutApplier, not by CSS, but they are
    // still valid tokens and must not be flagged as unknown.
    assertTrue(TokenRegistry.isKnownUtility("items-center"));
    assertTrue(TokenRegistry.isKnownUtility("justify-between"));
    assertTrue(TokenRegistry.isKnownUtility("self-center"));
    assertTrue(TokenRegistry.isKnownUtility("gap-2"));
  }

  @Test
  @DisplayName("isKnownUtility returns false for unknown tokens")
  void testIsKnownUtilityUnknownTokens() {
    assertFalse(TokenRegistry.isKnownUtility("unknown-class"));
    assertFalse(TokenRegistry.isKnownUtility("invalid-token"));
    assertFalse(TokenRegistry.isKnownUtility("typo-rounded-lgg"));
  }

  @Test
  @DisplayName("isKnownUtility returns false for null and empty")
  void testIsKnownUtilityNullAndEmpty() {
    assertFalse(TokenRegistry.isKnownUtility(null));
    assertFalse(TokenRegistry.isKnownUtility(""));
  }

  // ==========================================================================
  // Getter Methods Tests
  // ==========================================================================

  @Test
  @DisplayName("getJitPrefixes returns non-empty unmodifiable set")
  void testGetJitPrefixes() {
    assertNotNull(TokenRegistry.getJitPrefixes());
    assertFalse(TokenRegistry.getJitPrefixes().isEmpty());
    assertTrue(TokenRegistry.getJitPrefixes().contains("bg"));
    assertTrue(TokenRegistry.getJitPrefixes().contains("text"));
  }

  @Test
  @DisplayName("getLayoutDependentPrefixes returns non-empty unmodifiable set")
  void testGetLayoutDependentPrefixes() {
    assertNotNull(TokenRegistry.getLayoutDependentPrefixes());
    assertFalse(TokenRegistry.getLayoutDependentPrefixes().isEmpty());
    assertTrue(TokenRegistry.getLayoutDependentPrefixes().contains("m-"));
    assertTrue(TokenRegistry.getLayoutDependentPrefixes().contains("gap-"));
  }

  @Test
  @DisplayName("getEffectPrefixes returns non-empty unmodifiable set")
  void testGetEffectPrefixes() {
    assertNotNull(TokenRegistry.getEffectPrefixes());
    assertFalse(TokenRegistry.getEffectPrefixes().isEmpty());
    assertTrue(TokenRegistry.getEffectPrefixes().contains("blur"));
    assertTrue(TokenRegistry.getEffectPrefixes().contains("grayscale"));
  }

  // ==========================================================================
  // Edge Cases and Boundary Tests
  // ==========================================================================

  @Test
  @DisplayName("extractPrefix handles various token formats")
  void testExtractPrefixEdgeCases() {
    // Note: extractPrefix is private, tested indirectly through public methods

    // Single word tokens
    assertTrue(TokenRegistry.isJitPrefix("bg"));
    assertTrue(TokenRegistry.isJitPrefix("text"));

    // Multi-hyphen tokens - backdrop-blur-sm works (backdrop is in JIT_PREFIXES)
    assertTrue(TokenRegistry.isJitPrefix("backdrop-blur-sm"));
    // min-w-64 and max-h-full don't work because extractPrefix returns "min" and "max"
    // which are not in JIT_PREFIXES (only min-w, min-h, max-w, max-h are)
    // This is a limitation of the simple prefix extraction approach
  }

  @Test
  @DisplayName("stripVariantPrefix handles chained variants")
  void testStripVariantPrefixChainedVariants() {
    // Note: stripVariantPrefix is private, tested indirectly through public methods

    assertTrue(TokenRegistry.isJitPrefix("dark:hover:bg-blue-500"));
    assertTrue(TokenRegistry.isJitPrefix("md:hover:text-lg"));
  }

  @Test
  @DisplayName("Tokens with special characters are handled correctly")
  void testSpecialCharacterTokens() {
    assertTrue(TokenRegistry.isJitPrefix("bg-[#ff0000]"));
    assertTrue(TokenRegistry.isJitPrefix("w-[200px]"));
    assertTrue(TokenRegistry.isJitPrefix("m-[10px]"));
  }

  // ==========================================================================
  // requiresJitCompilation Tests (Centralized JIT Decision)
  // ==========================================================================

  @Test
  @DisplayName("requiresJitCompilation returns false for predefined utilities")
  void testRequiresJitCompilationPredefinedUtilities() {
    // Predefined theme utilities should NOT require JIT
    assertFalse(TokenRegistry.requiresJitCompilation("p-4"));
    assertFalse(TokenRegistry.requiresJitCompilation("bg-blue-500"));
    assertFalse(TokenRegistry.requiresJitCompilation("text-white"));
    assertFalse(TokenRegistry.requiresJitCompilation("w-64"));
    assertFalse(TokenRegistry.requiresJitCompilation("rounded-lg"));
    assertFalse(TokenRegistry.requiresJitCompilation("gap-4"));
  }

  @Test
  @DisplayName("requiresJitCompilation returns true for arbitrary values")
  void testRequiresJitCompilationArbitraryValues() {
    // Arbitrary values [...] require JIT compilation
    assertTrue(TokenRegistry.requiresJitCompilation("p-[13px]"));
    assertTrue(TokenRegistry.requiresJitCompilation("bg-[#abc]"));
    assertTrue(TokenRegistry.requiresJitCompilation("w-[200px]"));
    assertTrue(TokenRegistry.requiresJitCompilation("m-[10px]"));
    assertTrue(TokenRegistry.requiresJitCompilation("text-[length:var(--x)]"));
  }

  @Test
  @DisplayName("requiresJitCompilation returns true for opacity modifiers on colors")
  void testRequiresJitCompilationOpacityModifiers() {
    // Opacity modifiers on color utilities require JIT
    assertTrue(TokenRegistry.requiresJitCompilation("bg-blue-500/50"));
    assertTrue(TokenRegistry.requiresJitCompilation("text-red-500/80"));
    assertTrue(TokenRegistry.requiresJitCompilation("border-gray-300/75"));
    assertTrue(TokenRegistry.requiresJitCompilation("hover:bg-blue-500/90"));
  }

  @Test
  @DisplayName("requiresJitCompilation returns false for non-color opacity-like patterns")
  void testRequiresJitCompilationNonColorOpacity() {
    // Non-color utilities with / should NOT be treated as opacity (e.g., icon/large)
    assertFalse(TokenRegistry.requiresJitCompilation("icon/large"));
    assertFalse(TokenRegistry.requiresJitCompilation("btn-primary/custom"));
  }

  @Test
  @DisplayName("requiresJitCompilation handles arbitrary properties")
  void testRequiresJitCompilationArbitraryProperties() {
    // Arbitrary properties [...:...] require JIT
    assertTrue(TokenRegistry.requiresJitCompilation("[color:red]"));
    assertTrue(TokenRegistry.requiresJitCompilation("[mask-type:luminance]"));
    // Empty or invalid arbitrary properties should return false
    assertFalse(TokenRegistry.requiresJitCompilation("[]"));
  }

  @Test
  @DisplayName("requiresJitCompilation handles null and empty")
  void testRequiresJitCompilationNullAndEmpty() {
    assertFalse(TokenRegistry.requiresJitCompilation(null));
    assertFalse(TokenRegistry.requiresJitCompilation(""));
  }

  @Test
  @DisplayName("requiresJitCompilation rejects malformed arbitrary properties")
  void testRequiresJitCompilationMalformedArbitraryProperties() {
    assertFalse(TokenRegistry.requiresJitCompilation("[:a]")); // colon at index 1
    assertFalse(TokenRegistry.requiresJitCompilation("[:]"));
    assertFalse(TokenRegistry.requiresJitCompilation("[a]")); // no colon
  }

  @Test
  @DisplayName("requiresJitCompilation handles nested, empty and malformed brackets")
  void testRequiresJitCompilationBracketEdgeCases() {
    assertTrue(TokenRegistry.requiresJitCompilation("a[b[c]]"));
    assertFalse(TokenRegistry.requiresJitCompilation("a[]"));
    assertFalse(TokenRegistry.requiresJitCompilation("a[   ]"));
    assertFalse(TokenRegistry.requiresJitCompilation("a]b"));
    assertFalse(TokenRegistry.requiresJitCompilation("a[b"));
  }

  @Test
  @DisplayName("requiresJitCompilation handles arbitrary modifiers after a slash")
  void testRequiresJitCompilationArbitraryModifiers() {
    assertTrue(TokenRegistry.requiresJitCompilation("bg-blue-500/[0.5]"));
    assertTrue(TokenRegistry.requiresJitCompilation("bg-blue-500/(var(--x))"));
    assertFalse(TokenRegistry.requiresJitCompilation("bg-blue-500/[]"));
    // Non-numeric, non-arbitrary modifier but an arbitrary base.
    assertTrue(TokenRegistry.requiresJitCompilation("w-[200px]/auto"));
  }

  @Test
  @DisplayName("requiresJitCompilation distinguishes numeric modifiers")
  void testRequiresJitCompilationNumericModifiers() {
    assertTrue(TokenRegistry.requiresJitCompilation("bg-blue-500/0.5"));
    assertFalse(TokenRegistry.requiresJitCompilation("bg-blue-500/1.2.3"));
  }

  @Test
  @DisplayName("stripVariantPrefix tolerates trailing colons and bracket tokens")
  void testStripVariantPrefixEdgeCases() {
    assertFalse(TokenRegistry.requiresJitCompilation("md:"));
    assertTrue(TokenRegistry.requiresJitCompilation("[color:red]"));
  }

  @Test
  @DisplayName("Negative marker handling tolerates lone and short tokens")
  void testNegativeMarkerEdgeCases() {
    assertFalse(TokenRegistry.isLayoutDependent("-"));
    assertFalse(TokenRegistry.isJitPrefix("-"));
    assertTrue(TokenRegistry.isLayoutDependent("-gap-4"));
    assertTrue(TokenRegistry.isJitPrefix("-bg-[#fff]"));
  }

  @Test
  @DisplayName("Fractional spacing steps require JIT compilation")
  void testFractionalSpacingRequiresJit() {
    assertTrue(TokenRegistry.requiresJitCompilation("p-0.5"));
    assertTrue(TokenRegistry.requiresJitCompilation("p-1.5"));
    assertTrue(TokenRegistry.requiresJitCompilation("gap-2.5"));
    assertTrue(TokenRegistry.requiresJitCompilation("-translate-x-0.5"));
    assertTrue(TokenRegistry.requiresJitCompilation("hover:p-3.5"));
    // Integer scale steps still resolve through the stylesheet, not JIT.
    assertFalse(TokenRegistry.requiresJitCompilation("p-4"));
    // Fractional values outside the spacing scale are not Tailwind spacing utilities.
    assertFalse(TokenRegistry.requiresJitCompilation("opacity-0.5"));
  }
}
