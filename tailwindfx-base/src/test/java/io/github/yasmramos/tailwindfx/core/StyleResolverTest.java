package io.github.yasmramos.tailwindfx.core;

import static org.junit.jupiter.api.Assertions.*;

import io.github.yasmramos.tailwindfx.style.StyleToken;
import io.github.yasmramos.tailwindfx.theme.ThemeConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests for StyleResolver. */
class StyleResolverTest {

  private StyleResolver resolver;
  private ThemeConfig themeConfig;

  @BeforeEach
  void setUp() {
    themeConfig = ThemeConfig.defaultConfig();
    resolver = new StyleResolver(themeConfig);
  }

  @Test
  void testResolveScaleToken() {
    StyleToken token = StyleToken.parse("p-4");
    String result = resolver.resolve(token);

    assertNotNull(result);
    assertEquals("16px", result);
  }

  @Test
  void testResolveScaleTokenWithMultiplier() {
    StyleToken token = StyleToken.parse("p-8");
    String result = resolver.resolve(token);

    assertNotNull(result);
    assertEquals("32px", result);
  }

  @Test
  void testSpacingScaleMatchesTailwind() {
    // Tailwind: spacing unit = 0.25rem (4px). N => N * 4px.
    assertEquals("4px", resolver.resolve(StyleToken.parse("p-1")));
    assertEquals("8px", resolver.resolve(StyleToken.parse("p-2")));
    assertEquals("12px", resolver.resolve(StyleToken.parse("p-3")));
    assertEquals("4px", resolver.resolve(StyleToken.parse("w-1")));
    assertEquals("8px", resolver.resolve(StyleToken.parse("h-2")));
    assertEquals("12px", resolver.resolve(StyleToken.parse("gap-3")));
    assertEquals("8px", resolver.resolve(StyleToken.parse("mt-2")));
    assertEquals("4px", resolver.resolve(StyleToken.parse("px-1")));
  }

  @Test
  void testResolveColorToken() {
    StyleToken token = StyleToken.parse("bg-blue-500");
    String result = resolver.resolve(token);

    assertNotNull(result);
    // It must return the direct color value (hex) so JavaFX can convert it to a
    // Paint in inline styles. References to CSS variables (-color-blue-500) do
    // not work in inline styles.
    assertEquals("#3b82f6", result);
  }

  @Test
  void testResolveColorWithOpacity() {
    StyleToken token = StyleToken.parse("bg-red-500/50");
    String result = resolver.resolve(token);

    assertNotNull(result);
    assertTrue(result.startsWith("rgba("));
    assertTrue(result.contains("0.50"));
  }

  @Test
  void testResolveArbitraryValue() {
    StyleToken token = StyleToken.parse("w-[320px]");
    String result = resolver.resolve(token);

    assertNotNull(result);
    assertEquals("320px", result);
  }

  @Test
  void testResolveNamedFontSize() {
    StyleToken token = StyleToken.parse("text-lg");
    String result = resolver.resolve(token);

    assertNotNull(result);
    assertTrue(result.endsWith("px"));
  }

  @Test
  void testResolveHairlineSpacingValue() {
    // Tailwind's "px" is the literal 1px, for every family that takes a spacing value.
    for (String token :
        new String[] {
          "p-px", "px-px", "py-px", "pt-px", "pr-px", "pb-px", "pl-px",
          "m-px", "mx-px", "my-px", "mt-px", "mr-px", "mb-px", "ml-px",
          "gap-px", "gap-x-px", "gap-y-px", "space-x-px", "space-y-px",
          "w-px", "h-px", "min-w-px", "min-h-px", "max-w-px", "max-h-px",
          "translate-x-px", "translate-y-px", "inset-px", "top-px", "size-px"
        }) {
      assertEquals("1px", resolver.resolve(StyleToken.parse(token)), token);
    }
    assertEquals("-1px", resolver.resolve(StyleToken.parse("-p-px")), "-p-px");
    assertEquals("-1px", resolver.resolve(StyleToken.parse("-mt-px")), "-mt-px");
  }

  @Test
  void testResolveHairlineDoesNotLeakIntoOtherPrefixes() {
    // "px" stays an unknown value where it is not a spacing value.
    assertNull(resolver.resolve(StyleToken.parse("border-px")));
    assertNull(resolver.resolve(StyleToken.parse("bg-px")));
  }

  @Test
  void testResolveUnknownToken() {
    StyleToken token = StyleToken.parse("unknown-token");
    String result = resolver.resolve(token);

    assertNull(result);
  }

  @Test
  void testResolveNullToken() {
    String result = resolver.resolve(null);
    assertNull(result);
  }

  @Test
  void testResolveFractionalSpacing() {
    assertEquals("2px", resolver.resolve(StyleToken.parse("p-0.5")));
    assertEquals("6px", resolver.resolve(StyleToken.parse("p-1.5")));
    assertEquals("10px", resolver.resolve(StyleToken.parse("p-2.5")));
    assertEquals("14px", resolver.resolve(StyleToken.parse("p-3.5")));
    assertEquals("6px", resolver.resolve(StyleToken.parse("gap-1.5")));
    assertEquals("2px", resolver.resolve(StyleToken.parse("w-0.5")));
    assertEquals("-2px", resolver.resolve(StyleToken.parse("-translate-x-0.5")));
    // Fractional steps only exist on the spacing scale; other prefixes stay unresolved.
    assertNull(resolver.resolve(StyleToken.parse("opacity-0.5")));
  }
}
