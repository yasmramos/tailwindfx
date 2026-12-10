package io.github.yasmramos.tailwindfx.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.yasmramos.tailwindfx.style.StyleToken;
import io.github.yasmramos.tailwindfx.theme.ThemeConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests for CssPropertyMapper. */
class CssPropertyMapperTest {

  private CssPropertyMapper mapper;
  private ThemeConfig themeConfig;

  @BeforeEach
  void setUp() {
    themeConfig = ThemeConfig.defaultConfig();
    mapper = new CssPropertyMapper(themeConfig);
  }

  @Test
  void testMapPaddingProperty() {
    assertEquals("-fx-padding", mapper.mapToCssProperty("p"));
    assertEquals("-fx-padding", mapper.mapToCssProperty("px"));
    assertEquals("-fx-padding", mapper.mapToCssProperty("py"));
  }

  @Test
  void testMapMarginProperty() {
    // Margin properties return null because JavaFX doesn't support -fx-margin CSS property.
    // They are handled by Styles.java via HBox.setMargin(), VBox.setMargin(), GridPane.setMargin()
    assertNull(mapper.mapToCssProperty("m"));
    assertNull(mapper.mapToCssProperty("mx"));
    assertNull(mapper.mapToCssProperty("mt"));
    assertNull(mapper.mapToCssProperty("mr"));
    assertNull(mapper.mapToCssProperty("mb"));
    assertNull(mapper.mapToCssProperty("ml"));
  }

  @Test
  void testMapBackgroundColorProperty() {
    assertEquals("-fx-background-color", mapper.mapToCssProperty("bg"));
  }

  @Test
  void testMapTextColorProperty() {
    assertEquals("-fx-text-fill", mapper.mapToCssProperty("text"));
  }

  @Test
  void testMapWidthProperty() {
    assertEquals("-fx-pref-width", mapper.mapToCssProperty("w"));
  }

  @Test
  void testMapHeightProperty() {
    assertEquals("-fx-pref-height", mapper.mapToCssProperty("h"));
  }

  @Test
  void testMapOpacityProperty() {
    assertEquals("-fx-opacity", mapper.mapToCssProperty("opacity"));
  }

  @Test
  void testMapBorderRadiusProperty() {
    assertEquals("-fx-background-radius", mapper.mapToCssProperty("rounded"));
  }

  @Test
  void testMapUnknownProperty() {
    assertNull(mapper.mapToCssProperty("unknown"));
  }

  @Test
  void testResolveFontSize() {
    String result = mapper.resolveNamedValue("text", "lg");
    assertNotNull(result);
    assertTrue(result.endsWith("px"));
  }

  @Test
  void testResolveFontWeight() {
    assertEquals("700", mapper.resolveNamedValue("font", "bold"));
    assertEquals("400", mapper.resolveNamedValue("font", "normal"));
  }

  @Test
  void testResolveBorderRadius() {
    String result = mapper.resolveNamedValue("rounded", "lg");
    assertNotNull(result);
    assertTrue(result.endsWith("px"));
  }

  @Test
  void testResolveShadow() {
    String result = mapper.resolveNamedValue("shadow", "md");
    assertNotNull(result);
    assertTrue(result.contains("rgba"));
  }

  @Test
  void testResolveUnknownNamedValue() {
    assertNull(mapper.resolveNamedValue("unknown", "value"));
  }

  // ---------------------------------------------------------------------------
  // Generated-CSS bug fixes: opacity/scale must be unitless decimals, sub-prefix
  // axis handling for scale/gap, rounded border radius, full dropshadow signature.
  // ---------------------------------------------------------------------------

  private String resolveAndMap(String token) {
    StyleToken parsed = StyleToken.parse(token);
    String resolved = new StyleResolver(themeConfig).resolve(parsed);
    return mapper.map(parsed, resolved);
  }

  @Test
  void testOpacityEmitsDecimalNotPx() {
    assertEquals("-fx-opacity: 0.0;", resolveAndMap("opacity-0"));
    assertEquals("-fx-opacity: 0.1;", resolveAndMap("opacity-10"));
    assertEquals("-fx-opacity: 0.5;", resolveAndMap("opacity-50"));
    assertEquals("-fx-opacity: 1.0;", resolveAndMap("opacity-100"));
  }

  @Test
  void testScaleEmitsUnitlessFactorOnBothAxes() {
    String s50 = resolveAndMap("scale-50");
    assertNotNull(s50);
    assertTrue(s50.contains("-fx-scale-x: 0.5;"), s50);
    assertTrue(s50.contains("-fx-scale-y: 0.5;"), s50);
    assertFalse(s50.contains("px"), "scale values must never carry px: " + s50);

    String s100 = resolveAndMap("scale-100");
    assertTrue(s100.contains("-fx-scale-x: 1.0;"), s100);
    assertTrue(s100.contains("-fx-scale-y: 1.0;"), s100);
  }

  @Test
  void testScaleAxisSubPrefixes() {
    String sx = resolveAndMap("scale-x-50");
    assertEquals("-fx-scale-x: 0.5;", sx);

    String sy = resolveAndMap("scale-y-50");
    assertEquals("-fx-scale-y: 0.5;", sy);
  }

  @Test
  void testGapAxisSubPrefixes() {
    String gx = resolveAndMap("gap-x-4");
    assertEquals("-fx-hgap: 16px;", gx);

    String gy = resolveAndMap("gap-y-4");
    assertEquals("-fx-vgap: 16px;", gy);

    String g = resolveAndMap("gap-4");
    assertNotNull(g);
    assertTrue(g.contains("-fx-hgap: 16px;"), g);
    assertTrue(g.contains("-fx-vgap: 16px;"), g);
  }

  @Test
  void testRoundedEmitsBackgroundAndBorderRadius() {
    String result = resolveAndMap("rounded-lg");
    assertNotNull(result);
    assertTrue(result.contains("-fx-background-radius:"), result);
    assertTrue(result.contains("-fx-border-radius:"), result);
  }

  @Test
  void testRoundedScaleMatchesTailwind() {
    assertTrue(resolveAndMap("rounded-none").contains("0px"), resolveAndMap("rounded-none"));
    assertTrue(resolveAndMap("rounded-sm").contains("2px"), resolveAndMap("rounded-sm"));
    assertTrue(resolveAndMap("rounded").contains("4px"), resolveAndMap("rounded"));
    assertTrue(resolveAndMap("rounded-md").contains("6px"), resolveAndMap("rounded-md"));
    assertTrue(resolveAndMap("rounded-lg").contains("8px"), resolveAndMap("rounded-lg"));
    assertTrue(resolveAndMap("rounded-xl").contains("12px"), resolveAndMap("rounded-xl"));
    assertTrue(resolveAndMap("rounded-2xl").contains("16px"), resolveAndMap("rounded-2xl"));
    assertTrue(resolveAndMap("rounded-3xl").contains("24px"), resolveAndMap("rounded-3xl"));
  }

  @Test
  void testRoundedFullIsPillRadius() {
    String result = resolveAndMap("rounded-full");
    assertNotNull(result);
    assertTrue(result.contains("-fx-background-radius: 9999px"), result);
  }

  @Test
  void testShadowUsesFullJavaFxDropshadowSignature() {
    assertEquals(
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 2, 0, 0, 1);",
        resolveAndMap("shadow-sm"));
    assertEquals(
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 6, 0, 0, 4);",
        resolveAndMap("shadow-md"));
    assertEquals(
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 15, 0, 0, 10);",
        resolveAndMap("shadow-lg"));
    assertEquals(
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 25, 0, 0, 20);",
        resolveAndMap("shadow-xl"));
    assertEquals(
        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 50, 0, 0, 25);",
        resolveAndMap("shadow-2xl"));
    assertEquals(
        "-fx-effect: innershadow(gaussian, rgba(0,0,0,0.06), 4, 0, 0, 2);",
        resolveAndMap("shadow-inner"));
  }

  @Test
  void testFractionalSpacingMapsToCss() {
    assertEquals("-fx-padding: 2px;", resolveAndMap("p-0.5"));
    assertEquals("-fx-padding: 0px 6px 0px 6px;", resolveAndMap("px-1.5"));
    assertEquals("-fx-pref-width: 2px;", resolveAndMap("w-0.5"));
    assertEquals("-fx-hgap: 6px; -fx-vgap: 6px;", resolveAndMap("gap-1.5"));
    assertEquals("-fx-translate-x: -2px;", resolveAndMap("-translate-x-0.5"));
  }

  @Test
  void testRuntimeOnlyUtilitiesEmitNoCss() {
    // aspect-*, transition-*, duration-*, ease-* and animate-* have no real JavaFX CSS
    // equivalent; they are applied at runtime by AspectRatioProcessor / TransitionProcessor
    // and must not pollute the generated stylesheet with inert properties.
    assertNull(resolveAndMap("transition-all"));
    assertNull(resolveAndMap("duration-300"));
    assertNull(resolveAndMap("ease-in-out"));
    assertNull(resolveAndMap("animate-spin"));
    assertNull(resolveAndMap("aspect-square"));
  }

  // ---------------------------------------------------------------------------
  // Extended coverage: prefix -> property mapping and named-value resolution.
  // ---------------------------------------------------------------------------

  @Test
  void testMapRemainingPrefixes() {
    assertEquals("-fx-font-family", mapper.mapToCssProperty("font"));
    assertEquals("-fx-min-width", mapper.mapToCssProperty("min-w"));
    assertEquals("-fx-min-height", mapper.mapToCssProperty("min-h"));
    assertEquals("-fx-max-width", mapper.mapToCssProperty("max-w"));
    assertEquals("-fx-max-height", mapper.mapToCssProperty("max-h"));
    assertEquals("-fx-opacity", mapper.mapToCssProperty("opacity"));
    assertEquals("-fx-rotate", mapper.mapToCssProperty("rotate"));
    assertEquals("-fx-scale-x", mapper.mapToCssProperty("scale"));
    assertEquals("-fx-scale-y", mapper.mapToCssProperty("scale-y"));
    assertEquals("-fx-translate-x", mapper.mapToCssProperty("translate-x"));
    assertEquals("-fx-translate-y", mapper.mapToCssProperty("translate-y"));
    assertEquals("-fx-background-radius", mapper.mapToCssProperty("rounded"));
    assertEquals("-fx-effect", mapper.mapToCssProperty("shadow"));
    assertEquals("-fx-hgap", mapper.mapToCssProperty("gap"));
    assertEquals("-fx-vgap", mapper.mapToCssProperty("gap-y"));
    assertEquals("-fx-cursor", mapper.mapToCssProperty("cursor"));
    assertEquals("-fx-border-color", mapper.mapToCssProperty("border"));
  }

  @Test
  void testUnmappedPrefixesReturnNull() {
    // Utilities with no JavaFX CSS equivalent must return null to avoid invalid CSS.
    for (String p :
        new String[] {
          "pt", "top", "pr", "pb", "pl", "left",
          "visible", "hidden", "invisible", "overflow", "z", "resize",
          "skew-x", "skew-y", "blur", "brightness", "contrast", "grayscale", "invert", "sepia",
          "unknown-prefix"
        }) {
      assertNull(mapper.mapToCssProperty(p), "prefix should not map: " + p);
    }
  }

  @Test
  void testResolveNamedColors() {
    assertEquals("#ffffff", mapper.resolveNamedValue("bg", "white"));
    assertEquals("#000000", mapper.resolveNamedValue("bg", "black"));
    assertEquals("transparent", mapper.resolveNamedValue("bg", "transparent"));
    assertEquals("#ffffff", mapper.resolveNamedValue("text", "white"));
    assertEquals("#000000", mapper.resolveNamedValue("border", "black"));
    assertNull(mapper.resolveNamedValue("bg", "chartreuse"));
  }

  @Test
  void testResolveBorderStyles() {
    assertEquals("solid", mapper.resolveNamedValue("border", "solid"));
    assertEquals("dashed", mapper.resolveNamedValue("border", "dashed"));
    assertEquals("dotted", mapper.resolveNamedValue("border", "dotted"));
    assertEquals("none", mapper.resolveNamedValue("border", "none"));
    assertNull(mapper.resolveNamedValue("border", "wavy"));
  }

  @Test
  void testResolveCursors() {
    assertEquals("default", mapper.resolveNamedValue("cursor", "default"));
    assertEquals("hand", mapper.resolveNamedValue("cursor", "pointer"));
    assertEquals("text", mapper.resolveNamedValue("cursor", "text"));
    assertEquals("move", mapper.resolveNamedValue("cursor", "move"));
    assertEquals("wait", mapper.resolveNamedValue("cursor", "wait"));
    assertEquals("crosshair", mapper.resolveNamedValue("cursor", "crosshair"));
    assertEquals("open-hand", mapper.resolveNamedValue("cursor", "grab"));
    assertEquals("closed-hand", mapper.resolveNamedValue("cursor", "grabbing"));
    assertEquals("h-resize", mapper.resolveNamedValue("cursor", "col-resize"));
    assertEquals("v-resize", mapper.resolveNamedValue("cursor", "row-resize"));
    assertEquals("ne-resize", mapper.resolveNamedValue("cursor", "nesw-resize"));
    assertEquals("nw-resize", mapper.resolveNamedValue("cursor", "nwse-resize"));
    assertEquals("none", mapper.resolveNamedValue("cursor", "none"));
    assertNull(mapper.resolveNamedValue("cursor", "bogus"));
  }

  @Test
  void testResolveOverflowVisibilityResize() {
    assertEquals("hidden", mapper.resolveNamedValue("overflow", "hidden"));
    assertEquals("scroll", mapper.resolveNamedValue("overflow", "scroll"));
    assertEquals("auto", mapper.resolveNamedValue("overflow", "auto"));
    assertNull(mapper.resolveNamedValue("overflow", "clip"));

    assertEquals("visible", mapper.resolveNamedValue("visible", "visible"));
    assertEquals("hidden", mapper.resolveNamedValue("hidden", "hidden"));
    assertEquals("hidden", mapper.resolveNamedValue("invisible", "invisible"));

    assertEquals("none", mapper.resolveNamedValue("resize", "none"));
    assertEquals("horizontal", mapper.resolveNamedValue("resize", "x"));
    assertEquals("vertical", mapper.resolveNamedValue("resize", "y"));
    assertEquals("both", mapper.resolveNamedValue("resize", "both"));
    assertNull(mapper.resolveNamedValue("resize", "weird"));
  }

  @Test
  void testResolveDimensions() {
    assertEquals("-1", mapper.resolveNamedValue("w", "auto"));
    assertEquals("-1", mapper.resolveNamedValue("w", "min"));
    assertEquals("-1", mapper.resolveNamedValue("h", "max"));
    assertNull(mapper.resolveNamedValue("w", "huge"));
  }

  @Test
  void testResolveMaxWidth() {
    assertEquals("320px", mapper.resolveNamedValue("max-w", "xs"));
    assertEquals("384px", mapper.resolveNamedValue("max-w", "sm"));
    assertEquals("448px", mapper.resolveNamedValue("max-w", "md"));
    assertEquals("512px", mapper.resolveNamedValue("max-w", "lg"));
    assertEquals("576px", mapper.resolveNamedValue("max-w", "xl"));
    assertEquals("672px", mapper.resolveNamedValue("max-w", "2xl"));
    assertEquals("768px", mapper.resolveNamedValue("max-w", "3xl"));
    // "full" is not expressible as a JavaFX CSS length.
    assertNull(mapper.resolveNamedValue("max-w", "full"));
  }

  @Test
  void testResolveEffects() {
    assertEquals("0px", mapper.resolveNamedValue("blur", "none"));
    assertEquals("4px", mapper.resolveNamedValue("blur", "default"));
    assertEquals("32px", mapper.resolveNamedValue("blur", "3xl"));
    assertEquals("10px", mapper.resolveNamedValue("blur", "10"));
    assertNull(mapper.resolveNamedValue("blur", "nope"));

    assertEquals("0%", mapper.resolveNamedValue("brightness", "0"));
    assertEquals("150%", mapper.resolveNamedValue("brightness", "150"));
    assertEquals("123%", mapper.resolveNamedValue("brightness", "123"));

    assertEquals("200%", mapper.resolveNamedValue("contrast", "200"));
    assertEquals("75%", mapper.resolveNamedValue("grayscale", "75"));
    assertNull(mapper.resolveNamedValue("grayscale", "x"));
    assertEquals("40%", mapper.resolveNamedValue("invert", "40"));
    assertNull(mapper.resolveNamedValue("invert", "x"));
    assertEquals("60%", mapper.resolveNamedValue("sepia", "60"));
    assertNull(mapper.resolveNamedValue("sepia", "x"));
  }

  @Test
  void testResolveSkew() {
    assertEquals("0", mapper.resolveNamedValue("skew-x", "0"));
    assertEquals("0.0175", mapper.resolveNamedValue("skew-x", "1"));
    assertEquals("0.2126", mapper.resolveNamedValue("skew-y", "12"));
    assertEquals("0.1051", mapper.resolveNamedValue("skew-y", "6"));
    // Numeric degrees go through tan(radians).
    assertTrue(mapper.resolveNamedValue("skew-x", "45").startsWith("0.99"));
    assertNull(mapper.resolveNamedValue("skew-x", "abc"));
  }

  @Test
  void testResolveFontSizeAndWeight() {
    assertEquals("14px", mapper.resolveNamedValue("text", "sm"));
    assertEquals("36px", mapper.resolveNamedValue("text", "4xl"));
    assertNull(mapper.resolveNamedValue("text", "chartreuse"));

    assertEquals("100", mapper.resolveNamedValue("font", "thin"));
    assertEquals("900", mapper.resolveNamedValue("font", "black"));
    assertNull(mapper.resolveNamedValue("font", "bogus"));
  }

  @Test
  void testMapBorderWidthsAndStyles() {
    assertEquals("-fx-border-width: 1px;", resolveAndMap("border"));
    assertEquals("-fx-border-width: 2px;", resolveAndMap("border-2"));
    assertTrue(resolveAndMap("border-t-4").startsWith("-fx-border-width:"));
    assertTrue(resolveAndMap("border-x-2").contains("2px"));
    assertEquals("-fx-border-style: solid;", resolveAndMap("border-solid"));
    assertEquals("-fx-border-color: #000000;", resolveAndMap("border-black"));
  }

  @Test
  void testMapFontSizeAndWeightTokens() {
    assertEquals("-fx-font-size: 16px;", resolveAndMap("text-base"));
    assertEquals("-fx-font-weight: 700;", resolveAndMap("font-bold"));
    assertEquals("-fx-text-fill: #ffffff;", resolveAndMap("text-white"));
  }

  @Test
  void testMapRotateAndTranslate() {
    assertEquals("-fx-rotate: 45;", resolveAndMap("rotate-45"));
    assertEquals("-fx-translate-x: 16px;", resolveAndMap("translate-x-4"));
    assertEquals("-fx-translate-y: 16px;", resolveAndMap("translate-y-4"));
  }

  @Test
  void testMapPaddingAxisForms() {
    assertEquals("-fx-padding: 0px 16px 0px 16px;", resolveAndMap("px-4"));
    assertEquals("-fx-padding: 16px 0px 16px 0px;", resolveAndMap("py-4"));
    assertEquals("-fx-padding: 16px 0px 0px 0px;", resolveAndMap("pt-4"));
    assertEquals("-fx-padding: 0px 16px 0px 0px;", resolveAndMap("pr-4"));
    assertEquals("-fx-padding: 0px 0px 16px 0px;", resolveAndMap("pb-4"));
    assertEquals("-fx-padding: 0px 0px 0px 16px;", resolveAndMap("pl-4"));
  }

  @Test
  void testMapDimensionAndMaxWidthTokens() {
    assertEquals("-fx-pref-width: -1;", resolveAndMap("w-auto"));
    assertEquals("-fx-pref-height: -1;", resolveAndMap("h-auto"));
    assertEquals("-fx-max-width: 448px;", resolveAndMap("max-w-md"));
  }

  @Test
  void testMapNullInputs() {
    assertNull(mapper.map(null, "10px"));
    assertNull(mapper.map(StyleToken.parse("p-4"), null));
  }

  // ---------------------------------------------------------------------------
  // Additional branch coverage for named-value resolvers. The cases below cover
  // switch arms that the existing tests do not reach (remaining cursor keywords,
  // every explicit blur/brightness/contrast value, all skew steps, and the
  // right/bottom/left/y border side widths).
  // ---------------------------------------------------------------------------

  @Test
  void testResolveCursorValues() {
    assertEquals("default", mapper.resolveNamedValue("cursor", "default"));
    assertEquals("hand", mapper.resolveNamedValue("cursor", "pointer"));
    assertEquals("text", mapper.resolveNamedValue("cursor", "text"));
    assertEquals("move", mapper.resolveNamedValue("cursor", "move"));
    assertEquals("wait", mapper.resolveNamedValue("cursor", "wait"));
    assertEquals("wait", mapper.resolveNamedValue("cursor", "help"));
    assertEquals("crosshair", mapper.resolveNamedValue("cursor", "crosshair"));
    assertEquals("disappear", mapper.resolveNamedValue("cursor", "not-allowed"));
    assertEquals("default", mapper.resolveNamedValue("cursor", "context-menu"));
    assertEquals("text", mapper.resolveNamedValue("cursor", "vertical-text"));
    assertEquals("hand", mapper.resolveNamedValue("cursor", "alias"));
    assertEquals("move", mapper.resolveNamedValue("cursor", "all-scroll"));
    assertEquals("open-hand", mapper.resolveNamedValue("cursor", "grab"));
    assertEquals("closed-hand", mapper.resolveNamedValue("cursor", "grabbing"));
    assertEquals("h-resize", mapper.resolveNamedValue("cursor", "col-resize"));
    assertEquals("v-resize", mapper.resolveNamedValue("cursor", "row-resize"));
    assertEquals("n-resize", mapper.resolveNamedValue("cursor", "n-resize"));
    assertEquals("e-resize", mapper.resolveNamedValue("cursor", "e-resize"));
    assertEquals("s-resize", mapper.resolveNamedValue("cursor", "s-resize"));
    assertEquals("w-resize", mapper.resolveNamedValue("cursor", "w-resize"));
    assertEquals("ne-resize", mapper.resolveNamedValue("cursor", "ne-resize"));
    assertEquals("nw-resize", mapper.resolveNamedValue("cursor", "nw-resize"));
    assertEquals("se-resize", mapper.resolveNamedValue("cursor", "se-resize"));
    assertEquals("sw-resize", mapper.resolveNamedValue("cursor", "sw-resize"));
    assertEquals("ne-resize", mapper.resolveNamedValue("cursor", "nesw-resize"));
    assertEquals("nw-resize", mapper.resolveNamedValue("cursor", "nwse-resize"));
    assertEquals("none", mapper.resolveNamedValue("cursor", "none"));
    assertNull(mapper.resolveNamedValue("cursor", "bogus"));
  }

  @Test
  void testResolveBlurValues() {
    assertEquals("0px", mapper.resolveNamedValue("blur", "none"));
    assertEquals("2px", mapper.resolveNamedValue("blur", "sm"));
    assertEquals("4px", mapper.resolveNamedValue("blur", "default"));
    assertEquals("8px", mapper.resolveNamedValue("blur", "md"));
    assertEquals("12px", mapper.resolveNamedValue("blur", "lg"));
    assertEquals("16px", mapper.resolveNamedValue("blur", "xl"));
    assertEquals("24px", mapper.resolveNamedValue("blur", "2xl"));
    assertEquals("32px", mapper.resolveNamedValue("blur", "3xl"));
    assertEquals("10px", mapper.resolveNamedValue("blur", "10"));
    assertNull(mapper.resolveNamedValue("blur", "bogus"));
  }

  @Test
  void testResolveBrightnessValues() {
    assertEquals("0%", mapper.resolveNamedValue("brightness", "0"));
    assertEquals("50%", mapper.resolveNamedValue("brightness", "50"));
    assertEquals("75%", mapper.resolveNamedValue("brightness", "75"));
    assertEquals("90%", mapper.resolveNamedValue("brightness", "90"));
    assertEquals("95%", mapper.resolveNamedValue("brightness", "95"));
    assertEquals("100%", mapper.resolveNamedValue("brightness", "100"));
    assertEquals("105%", mapper.resolveNamedValue("brightness", "105"));
    assertEquals("110%", mapper.resolveNamedValue("brightness", "110"));
    assertEquals("125%", mapper.resolveNamedValue("brightness", "125"));
    assertEquals("150%", mapper.resolveNamedValue("brightness", "150"));
    assertEquals("200%", mapper.resolveNamedValue("brightness", "200"));
    assertEquals("37%", mapper.resolveNamedValue("brightness", "37"));
  }

  @Test
  void testResolveContrastValues() {
    assertEquals("0%", mapper.resolveNamedValue("contrast", "0"));
    assertEquals("50%", mapper.resolveNamedValue("contrast", "50"));
    assertEquals("75%", mapper.resolveNamedValue("contrast", "75"));
    assertEquals("100%", mapper.resolveNamedValue("contrast", "100"));
    assertEquals("125%", mapper.resolveNamedValue("contrast", "125"));
    assertEquals("150%", mapper.resolveNamedValue("contrast", "150"));
    assertEquals("200%", mapper.resolveNamedValue("contrast", "200"));
    assertEquals("42%", mapper.resolveNamedValue("contrast", "42"));
  }

  @Test
  void testResolveGrayscaleInvertSepiaValues() {
    for (String prefix : new String[] {"grayscale", "invert", "sepia"}) {
      assertEquals("0%", mapper.resolveNamedValue(prefix, "0"));
      assertEquals("100%", mapper.resolveNamedValue(prefix, "100"));
      assertEquals("60%", mapper.resolveNamedValue(prefix, "60"));
      assertNull(mapper.resolveNamedValue(prefix, "bogus"));
    }
  }

  @Test
  void testResolveSkewValues() {
    for (String prefix : new String[] {"skew-x", "skew-y"}) {
      assertEquals("0", mapper.resolveNamedValue(prefix, "0"));
      assertEquals("0.0175", mapper.resolveNamedValue(prefix, "1"));
      assertEquals("0.0349", mapper.resolveNamedValue(prefix, "2"));
      assertEquals("0.0524", mapper.resolveNamedValue(prefix, "3"));
      assertEquals("0.1051", mapper.resolveNamedValue(prefix, "6"));
      assertEquals("0.2126", mapper.resolveNamedValue(prefix, "12"));
      assertEquals(
          String.valueOf(Math.tan(Math.toRadians(45))),
          mapper.resolveNamedValue(prefix, "45"));
      assertNull(mapper.resolveNamedValue(prefix, "bogus"));
    }
  }

  @Test
  void testResolveBorderRadiusAndShadowValues() {
    for (String r : new String[] {"none", "sm", "default", "md", "lg", "xl", "2xl", "3xl", "full"}) {
      assertNotNull(mapper.resolveNamedValue("rounded", r), "rounded-" + r);
    }
    assertNull(mapper.resolveNamedValue("rounded", "bogus"));

    for (String s : new String[] {"default", "sm", "md", "lg", "xl", "2xl", "inner"}) {
      assertNotNull(mapper.resolveNamedValue("shadow", s), "shadow-" + s);
    }
    assertNull(mapper.resolveNamedValue("shadow", "none"));
    assertNull(mapper.resolveNamedValue("shadow", "bogus"));
  }

  @Test
  void testMapBorderSideWidths() {
    assertTrue(resolveAndMap("border-t-4").contains("4px 0px 0px 0px"));
    assertTrue(resolveAndMap("border-r-4").contains("0px 4px 0px 0px"));
    assertTrue(resolveAndMap("border-b-4").contains("0px 0px 4px 0px"));
    assertTrue(resolveAndMap("border-l-4").contains("0px 0px 0px 4px"));
    assertTrue(resolveAndMap("border-x-4").contains("0px 4px 0px 4px"));
    assertTrue(resolveAndMap("border-y-4").contains("4px 0px 4px 0px"));
  }

  @Test
  void testMaxWidthAndLargeFontScales() {
    assertTrue(resolveAndMap("max-w-4xl").contains("896px"), resolveAndMap("max-w-4xl"));
    assertTrue(resolveAndMap("max-w-5xl").contains("1024px"), resolveAndMap("max-w-5xl"));
    assertTrue(resolveAndMap("max-w-6xl").contains("1152px"), resolveAndMap("max-w-6xl"));
    assertTrue(resolveAndMap("max-w-7xl").contains("1280px"), resolveAndMap("max-w-7xl"));
    assertTrue(resolveAndMap("text-5xl").contains("48px"), resolveAndMap("text-5xl"));
    assertTrue(resolveAndMap("text-7xl").contains("72px"), resolveAndMap("text-7xl"));
    assertTrue(resolveAndMap("text-9xl").contains("128px"), resolveAndMap("text-9xl"));
  }

  @Test
  void testSpacingScaleEmitsTailwindPixels() {
    // Tailwind: N => N * 4px. This used to yield 2/4/6px for p-1/p-2/p-3.
    assertTrue(resolveAndMap("p-1").contains("4px"), resolveAndMap("p-1"));
    assertTrue(resolveAndMap("p-2").contains("8px"), resolveAndMap("p-2"));
    assertTrue(resolveAndMap("p-3").contains("12px"), resolveAndMap("p-3"));
    assertTrue(resolveAndMap("px-1").contains("0px 4px 0px 4px"), resolveAndMap("px-1"));
    assertTrue(resolveAndMap("p-4").contains("16px"), resolveAndMap("p-4"));
  }
}
