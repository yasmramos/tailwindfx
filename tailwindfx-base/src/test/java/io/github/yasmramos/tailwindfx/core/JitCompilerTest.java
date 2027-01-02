package io.github.yasmramos.tailwindfx.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests for JitCompiler with gradient support. */
@DisplayName("JitCompiler Tests")
class JitCompilerTest {

  @Nested
  @DisplayName("Padding Merge")
  class PaddingMergeTests {

    @Test
    @DisplayName("Should merge p-3 and px-4 keeping the vertical inset")
    void testPaddingWithHorizontalAxisOverride() {
      assertEquals(
          "-fx-padding: 12px 16px 12px 16px;",
          JitCompiler.compileBatch("p-3", "px-4").inlineStyle());
    }

    @Test
    @DisplayName("Should merge px-4 and py-2")
    void testHorizontalAndVerticalAxisPadding() {
      assertEquals(
          "-fx-padding: 8px 16px 8px 16px;",
          JitCompiler.compileBatch("px-4", "py-2").inlineStyle());
    }

    @Test
    @DisplayName("Should merge p-4 and pt-0 keeping the other sides")
    void testPaddingWithTopOverride() {
      assertEquals(
          "-fx-padding: 0px 16px 16px 16px;",
          JitCompiler.compileBatch("p-4", "pt-0").inlineStyle());
    }

    @Test
    @DisplayName("Should expand a lone p-3 to all sides")
    void testLonePadding() {
      assertEquals(
          "-fx-padding: 12px 12px 12px 12px;", JitCompiler.compileBatch("p-3").inlineStyle());
    }

    @Test
    @DisplayName("Should expand a lone px-4 with zero vertical inset")
    void testLoneHorizontalAxisPadding() {
      assertEquals(
          "-fx-padding: 0px 16px 0px 16px;", JitCompiler.compileBatch("px-4").inlineStyle());
    }
  }

  @Nested
  @DisplayName("Ring Merge")
  class RingMergeTests {

    @Test
    @DisplayName("Should keep an explicit ring width when the colour token follows it")
    void testRingWidthSurvivesColourToken() {
      assertEquals(
          "-fx-border-color: #3b82f6; -fx-border-width: 2px; -fx-border-style: solid;",
          JitCompiler.compileBatch("ring-2", "ring-blue-500").inlineStyle());
    }

    @Test
    @DisplayName("Should keep an explicit ring width when it follows the colour token")
    void testRingWidthAfterColourToken() {
      assertEquals(
          "-fx-border-color: #3b82f6; -fx-border-width: 4px; -fx-border-style: solid;",
          JitCompiler.compileBatch("ring-blue-500", "ring-4").inlineStyle());
    }

    @Test
    @DisplayName("Should keep the default width for a lone colour token")
    void testLoneRingColour() {
      assertEquals(
          "-fx-border-color: #3b82f6; -fx-border-width: 1px;",
          JitCompiler.compileBatch("ring-blue-500").inlineStyle());
    }

    @Test
    @DisplayName("Should keep a lone ring width unchanged")
    void testLoneRingWidth() {
      assertEquals(
          "-fx-border-width: 2px; -fx-border-style: solid;",
          JitCompiler.compileBatch("ring-2").inlineStyle());
    }

    @Test
    @DisplayName("Should let ring-0 win over the default width of a colour token")
    void testRingZeroWithColour() {
      assertEquals(
          "-fx-border-color: #3b82f6; -fx-border-width: 0px;",
          JitCompiler.compileBatch("ring-0", "ring-blue-500").inlineStyle());
    }

    @Test
    @DisplayName("Should apply the last ring width of the batch")
    void testLastRingWidthWins() {
      assertEquals(
          "-fx-border-width: 8px; -fx-border-style: solid;",
          JitCompiler.compileBatch("ring-2", "ring-8").inlineStyle());
    }

    @Test
    @DisplayName("Should keep ring-offset tokens out of the border merge")
    void testRingOffsetIsNotMerged() {
      assertEquals(
          "-fx-padding: 2px;", JitCompiler.compileBatch("ring-offset-2").inlineStyle());
    }
  }

  @Nested
  @DisplayName("Gradient Support")
  class GradientSupportTests {

    @Test
    @DisplayName("Should compile bg-gradient-to-b with from/to colors")
    void testGradientDirectionBottom() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-b", "from-blue-500", "to-purple-600");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("linear-gradient"));
      assertTrue(result.inlineStyle().contains("to bottom"));
    }

    @Test
    @DisplayName("Should compile bg-gradient-to-r with colors")
    void testGradientDirectionRight() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-r", "from-gray-800", "to-gray-900");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("to right"));
    }

    @Test
    @DisplayName("Should compile gradient with via color stop")
    void testGradientWithViaStop() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch(
              "bg-gradient-to-r", "from-blue-500", "via-purple-500", "to-pink-500");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("linear-gradient"));
    }

    @Test
    @DisplayName("Should compile bg-gradient-to-br (bottom right)")
    void testGradientBottomRight() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-br", "from-blue-500", "to-purple-600");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("to bottom right"));
    }

    @Test
    @DisplayName("Should handle all 8 gradient directions")
    void testAllGradientDirections() {
      String[] directions = {
        "bg-gradient-to-t", "bg-gradient-to-tr", "bg-gradient-to-r",
        "bg-gradient-to-br", "bg-gradient-to-b", "bg-gradient-to-bl",
        "bg-gradient-to-l", "bg-gradient-to-tl"
      };
      String[] expectedDirs = {
        "to top", "to top right", "to right", "to bottom right",
        "to bottom", "to bottom left", "to left", "to top left"
      };

      for (int i = 0; i < directions.length; i++) {
        JitCompiler.BatchResult result =
            JitCompiler.compileBatch(directions[i], "from-blue-500", "to-purple-600");

        assertTrue(
            result.hasInlineStyle(), "Gradient " + directions[i] + " should produce inline style");
        assertTrue(
            result.inlineStyle().contains(expectedDirs[i]),
            "Should contain direction: " + expectedDirs[i]);
      }
    }

    @Test
    @DisplayName("Should compile a complete gradient passed as one string")
    void testWholeGradientString() {
      // A single array element containing a full gradient must be split into its parts
      // instead of being treated as an unknown direction token.
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-r from-blue-500 to-red-500");

      assertTrue(result.hasInlineStyle(), "Whole gradient string should produce inline style");
      assertTrue(result.inlineStyle().contains("linear-gradient"));
      assertTrue(result.inlineStyle().contains("to right"));
      assertTrue(result.inlineStyle().contains("#3b82f6"));
      assertTrue(result.inlineStyle().contains("#ef4444"));
    }

    @Test
    @DisplayName("Should resolve Tailwind color names to hex")
    void testColorResolution() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-b", "from-blue-500", "to-purple-600");

      // Should contain hex color codes
      assertTrue(result.inlineStyle().contains("#"));
    }

    @Test
    @DisplayName("Should require at least one color for gradient")
    void testGradientDefaultColors() {
      // Gradient without colors should fail explicitly (no silent defaults)
      JitCompiler.BatchResult result = JitCompiler.compileBatch("bg-gradient-to-b");

      // Should NOT have inline style since no valid colors were provided
      assertFalse(result.hasInlineStyle());
    }

    @Test
    @DisplayName("Should build gradient with only from-* color")
    void testGradientWithOnlyFromColor() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-b", "from-blue-500");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("#3b82f6")); // blue-500 hex
    }

    @Test
    @DisplayName("Should build gradient with only to-* color")
    void testGradientWithOnlyToColor() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-gradient-to-b", "to-purple-600");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("#9333ea")); // purple-600 hex
    }

    @Test
    @DisplayName("Should compile a single gradient stop token to an inline gradient")
    void testSingleGradientTokenCompilesInline() {
      JitCompiler.CompileResult result = JitCompiler.compile("from-blue-500");

      assertTrue(result.isKnown());
      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-background-color"));
      assertTrue(result.inlineStyle().contains("#3b82f6"));
    }

    @Test
    @DisplayName("Should fall back to a CSS class when a gradient token has no color")
    void testGradientTokenWithoutColorFallsBackToCssClass() {
      // Direction-only tokens carry no color stops, so there is nothing to render inline.
      JitCompiler.CompileResult result = JitCompiler.compile("bg-gradient-to-r");

      assertTrue(result.isKnown());
      assertFalse(result.hasInlineStyle());
      assertTrue(result.hasCssClass());
    }

    @Test
    @DisplayName("Should cache single gradient tokens like any other token")
    void testSingleGradientTokenIsCached() {
      JitCompiler.clearCache();

      JitCompiler.compile("from-blue-500");
      assertEquals(1, JitCompiler.cacheSize());

      // A second compilation of the same token must not grow the cache.
      JitCompiler.compile("from-blue-500");
      assertEquals(1, JitCompiler.cacheSize());
    }
  }

  @Nested
  @DisplayName("Basic Token Compilation")
  class BasicTokenTests {

    @Test
    @DisplayName("Should compile padding tokens")
    void testPadding() {
      JitCompiler.CompileResult result = JitCompiler.compile("p-4");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-padding"));
    }

    @Test
    @DisplayName("Should compile background color tokens")
    void testBackgroundColor() {
      JitCompiler.CompileResult result = JitCompiler.compile("bg-blue-500");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-background-color"));
    }

    @Test
    @DisplayName("Should compile text color tokens")
    void testTextColor() {
      JitCompiler.CompileResult result = JitCompiler.compile("text-gray-900");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-text-fill"));
    }

    @Test
    @DisplayName("Should compile border radius tokens")
    void testBorderRadius() {
      JitCompiler.CompileResult result = JitCompiler.compile("rounded-lg");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-background-radius"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"p-4", "p-8", "p-2", "p-6"})
    @DisplayName("Should compile various padding values")
    void testVariousPadding(String token) {
      JitCompiler.CompileResult result = JitCompiler.compile(token);

      assertTrue(result.hasInlineStyle());
    }
  }

  @Nested
  @DisplayName("Batch Compilation")
  class BatchTests {

    @Test
    @DisplayName("Should compile multiple tokens in batch")
    void testBatchCompile() {
      JitCompiler.BatchResult result =
          JitCompiler.compileBatch("bg-white", "p-4", "rounded-lg", "shadow-md");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.cssClasses().isEmpty());
    }

    @Test
    @DisplayName("Should handle empty tokens gracefully")
    void testEmptyBatch() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch();

      assertNotNull(result);
    }

    @Test
    @DisplayName("Should skip null and blank tokens")
    void testSkipNullAndBlank() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch(null, "", "  ", "p-4");

      assertTrue(result.hasInlineStyle());
    }

    @Test
    @DisplayName("Should handle tokens with spaces")
    void testTokensWithSpaces() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch("bg-white p-4 rounded-lg");

      assertTrue(result.hasInlineStyle());
    }
  }

  @Nested
  @DisplayName("Ring Utilities")
  class RingTests {

    @Test
    @DisplayName("Should compile ring-0")
    void testRingZero() {
      JitCompiler.CompileResult result = JitCompiler.compile("ring-0");

      assertNotNull(result);
    }

    @Test
    @DisplayName("Should compile ring with default width")
    void testRingDefault() {
      JitCompiler.CompileResult result = JitCompiler.compile("ring");

      assertNotNull(result);
    }

    @Test
    @DisplayName("Should compile colored ring")
    void testColoredRing() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch("ring-2", "ring-blue-500");

      assertNotNull(result);
    }

    @Test
    @DisplayName("compileBatch routes ring width through RingProcessor")
    void testRingWidthEmitsInlineBorder() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch("ring-2");

      assertTrue(result.hasInlineStyle(), "ring-2 must produce an inline style");
      assertTrue(result.inlineStyle().contains("-fx-border-width: 2px"), result.inlineStyle());
      assertFalse(
          result.cssClasses().contains("ring-2"),
          "ring-2 must not fall back to a dead CSS class");
    }

    @Test
    @DisplayName("compileBatch routes ring color through RingProcessor")
    void testRingColorEmitsInlineBorderColor() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch("ring-blue-500");

      assertTrue(result.hasInlineStyle(), "ring-blue-500 must produce an inline style");
      assertTrue(result.inlineStyle().contains("-fx-border-color"), result.inlineStyle());
      assertTrue(result.inlineStyle().contains("#3b82f6"), result.inlineStyle());
    }

    @Test
    @DisplayName("compileBatch routes both ring width and color through RingProcessor")
    void testRingWidthAndColorCombined() {
      JitCompiler.BatchResult result = JitCompiler.compileBatch("ring-2", "ring-blue-500");

      assertTrue(result.inlineStyle().contains("-fx-border-width"), result.inlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-border-color"), result.inlineStyle());
      assertTrue(result.cssClasses().isEmpty(), result.cssClasses().toString());
    }
  }

  @Nested
  @DisplayName("Border Styles")
  class BorderStyleTests {

    @Test
    @DisplayName("Should compile border-solid")
    void testBorderSolid() {
      JitCompiler.CompileResult result = JitCompiler.compile("border-solid");

      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("-fx-border-style"));
    }

    @Test
    @DisplayName("Should compile border-dashed")
    void testBorderDashed() {
      JitCompiler.CompileResult result = JitCompiler.compile("border-dashed");

      assertTrue(result.hasInlineStyle());
    }

    @Test
    @DisplayName("Should compile border-width utilities")
    void testBorderWidth() {
      JitCompiler.CompileResult result = JitCompiler.compile("border-2");

      // border-2 compiles to border-width property
      assertTrue(result.hasInlineStyle());
      assertTrue(result.inlineStyle().contains("border"));
    }

    @Test
    @DisplayName("Bare border compiles to a 1px border width")
    void testBareBorder() {
      JitCompiler.CompileResult result = JitCompiler.compile("border");

      assertTrue(result.hasInlineStyle(), "bare border must not be a no-op");
      assertTrue(result.inlineStyle().contains("-fx-border-width: 1px"), result.inlineStyle());
    }

    @Test
    @DisplayName("Side border utilities expand to the four-value width form")
    void testSideBorders() {
      assertTrue(
          JitCompiler.compile("border-t").inlineStyle().contains("-fx-border-width: 1px 0px 0px 0px"),
          JitCompiler.compile("border-t").inlineStyle());
      assertTrue(
          JitCompiler.compile("border-x").inlineStyle().contains("-fx-border-width: 0px 1px 0px 1px"),
          JitCompiler.compile("border-x").inlineStyle());
      assertTrue(
          JitCompiler.compile("border-l-4").inlineStyle().contains("-fx-border-width: 0px 0px 0px 4px"),
          JitCompiler.compile("border-l-4").inlineStyle());
    }
  }

  @Nested
  @DisplayName("Cache Management")
  class CacheTests {

    @Test
    @DisplayName("Should cache compiled tokens")
    void testCaching() {
      JitCompiler.clearCache();
      int initialSize = JitCompiler.cacheSize();

      JitCompiler.compile("p-4");
      int afterCompile = JitCompiler.cacheSize();

      assertEquals(initialSize + 1, afterCompile);
    }

    @Test
    @DisplayName("Should clear cache")
    void testClearCache() {
      JitCompiler.compile("p-4");
      JitCompiler.clearCache();

      assertEquals(0, JitCompiler.cacheSize());
    }
  }

  @Nested
  @DisplayName("Debug Mode")
  class DebugModeTests {

    @Test
    @DisplayName("Should toggle debug mode")
    void testDebugMode() {
      boolean original = JitCompiler.isDebug();

      JitCompiler.setDebug(true);
      assertTrue(JitCompiler.isDebug());

      JitCompiler.setDebug(false);
      assertFalse(JitCompiler.isDebug());

      JitCompiler.setDebug(original); // restore
    }
  }

  @Nested
  @DisplayName("Container query tokens")
  class ContainerQueryTests {

    @Test
    @DisplayName("Should not emit a @container declaration JavaFX would ignore")
    void testContainerQueryProducesNoInlineCss() {
      var result = JitCompiler.compileBatch("@min-lg:text-xl");
      assertEquals("", result.inlineStyle().trim());
      assertTrue(result.cssClasses().isEmpty(), result.cssClasses().toString());
    }

    @Test
    @DisplayName("Should leave the other tokens of the batch untouched")
    void testContainerQueryDoesNotDisturbOtherTokens() {
      var result = JitCompiler.compileBatch("p-4", "@min-lg:text-xl");
      assertTrue(result.inlineStyle().contains("-fx-padding"), result.inlineStyle());
      assertFalse(result.inlineStyle().contains("@container"), result.inlineStyle());
    }
  }

  @Nested
  @DisplayName("Hairline (px) spacing value")
  class HairlineValueTests {

    @Test
    @DisplayName("Should resolve p-px to a single pixel of padding")
    void testPaddingHairline() {
      assertEquals("-fx-padding: 1px;", JitCompiler.compile("p-px").inlineStyle());
    }

    @Test
    @DisplayName("Should resolve the axis and side padding forms")
    void testPaddingAxisHairline() {
      assertEquals("-fx-padding: 0px 1px 0px 1px;", JitCompiler.compile("px-px").inlineStyle());
      assertEquals("-fx-padding: 1px 0px 1px 0px;", JitCompiler.compile("py-px").inlineStyle());
      assertEquals("-fx-padding: 0px 0px 0px 1px;", JitCompiler.compile("pl-px").inlineStyle());
    }

    @Test
    @DisplayName("Should merge the hairline with the other padding of a batch")
    void testPaddingHairlineMergesInBatch() {
      assertEquals(
          "-fx-padding: 1px 16px 1px 16px;",
          JitCompiler.compileBatch("py-px", "px-4").inlineStyle());
    }

    @Test
    @DisplayName("Should resolve gap-px on both axes")
    void testGapHairline() {
      assertEquals("-fx-hgap: 1px; -fx-vgap: 1px;", JitCompiler.compile("gap-px").inlineStyle());
      assertEquals("-fx-hgap: 1px;", JitCompiler.compile("gap-x-px").inlineStyle());
    }

    @Test
    @DisplayName("Should resolve the size and translate forms")
    void testDimensionHairline() {
      assertEquals("-fx-pref-width: 1px;", JitCompiler.compile("w-px").inlineStyle());
      assertEquals("-fx-pref-height: 1px;", JitCompiler.compile("h-px").inlineStyle());
      assertEquals("-fx-min-width: 1px;", JitCompiler.compile("min-w-px").inlineStyle());
      assertEquals("-fx-max-height: 1px;", JitCompiler.compile("max-h-px").inlineStyle());
      assertEquals("-fx-translate-x: 1px;", JitCompiler.compile("translate-x-px").inlineStyle());
    }

    @Test
    @DisplayName("Should honour the negative form")
    void testNegativeHairline() {
      assertEquals("-fx-padding: -1px;", JitCompiler.compile("-p-px").inlineStyle());
    }

    @Test
    @DisplayName("Should not change the other spacing spellings")
    void testOtherSpacingValuesUnchanged() {
      assertEquals("-fx-padding: 1px;", JitCompiler.compile("p-[1px]").inlineStyle());
      assertEquals("-fx-padding: 2px;", JitCompiler.compile("p-0.5").inlineStyle());
      assertEquals("-fx-padding: 0px;", JitCompiler.compile("p-0").inlineStyle());
      assertEquals("-fx-padding: 16px;", JitCompiler.compile("p-4").inlineStyle());
    }

    @Test
    @DisplayName("Should report the hairline token as known with a real declaration")
    void testHairlineIsKnown() {
      var result = JitCompiler.compile("p-px");
      assertTrue(result.isKnown());
      assertTrue(result.hasInlineStyle());
      assertTrue(result.cssClass() == null || result.cssClass().isEmpty(), "no class fallback");
    }
  }
}
