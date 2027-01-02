package io.github.yasmramos.tailwindfx.core;

import io.github.yasmramos.tailwindfx.style.StyleToken;
import io.github.yasmramos.tailwindfx.theme.ThemeConfig;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * StyleResolver — Resolves Tailwind tokens into style values.
 *
 * <p>Responsibility: Convert StyleTokens into concrete CSS values. Does not handle caching,
 * logging, or metrics. Only pure resolution.
 *
 * <p>Examples: - Token(p-4, scale=4) → "16px" - Token(bg-blue-500) → "rgb(59,130,246)" -
 * Token(w-[320px]) → "320px"
 */
public final class StyleResolver {

  private final ThemeConfig themeConfig;
  private final CssPropertyMapper propertyMapper;

  public StyleResolver(ThemeConfig themeConfig) {
    this.themeConfig = themeConfig;
    this.propertyMapper = new CssPropertyMapper(themeConfig);
  }

  /**
   * Resolves a token into a CSS property value.
   *
   * @return CSS value or null if the token cannot be resolved
   */
  public String resolve(StyleToken token) {
    if (token == null || token.kind == StyleToken.Kind.UNKNOWN) {
      return null;
    }

    return switch (token.kind) {
      case SCALE -> resolveScale(token);
      case FRACTIONAL -> resolveFractional(token);
      case COLOR_SHADE -> resolveColor(token);
      case ARBITRARY -> resolveArbitrary(token);
      case NAMED -> resolveNamed(token);
      default -> null;
    };
  }

  /** Prefixes whose fractional steps (p-0.5, gap-1.5, ...) are Tailwind spacing values. */
  private static final Set<String> FRACTIONAL_SPACING_PREFIXES =
      Set.of(
          "p", "m", "w", "h", "gap", "translate", "inset", "top", "right", "bottom", "left",
          "size", "space");

  private String resolveFractional(StyleToken token) {
    if (token.scaleDecimal == null || !FRACTIONAL_SPACING_PREFIXES.contains(token.prefix)) {
      return null;
    }
    // Tailwind spacing unit is 0.25rem (4px): 0.5 -> 2px, 1.5 -> 6px, 2.5 -> 10px, 3.5 -> 14px.
    double px = token.scaleDecimal * 4.0;
    if (token.negative) {
      px = -px;
    }
    return formatPx(px);
  }

  private static String formatPx(double px) {
    if (px == Math.rint(px)) {
      return (long) px + "px";
    }
    String s = String.format(Locale.ROOT, "%.2f", px).replaceAll("0+$", "");
    if (s.endsWith(".")) {
      s = s.substring(0, s.length() - 1);
    }
    return s + "px";
  }

  private String resolveScale(StyleToken token) {
    // Special handling for border widths: border-0, border-2, border-4, border-8
    // These should use the scale value directly as pixels (not from spacing table)
    if ("border".equals(token.prefix) && token.scale != null) {
      return token.scale + "px";
    }

    // Special handling for rotate: use scale directly as degrees, with sign, no 'px' suffix
    if ("rotate".equals(token.prefix)) {
      int value = token.signedScale();
      return String.valueOf(value);
    }

    // Special handling for opacity: Tailwind scales are percentages (0-100), JavaFX
    // -fx-opacity expects a decimal in [0.0, 1.0]. Never emit px here.
    if ("opacity".equals(token.prefix)) {
      return formatDecimal(token.scale / 100.0);
    }

    // Special handling for scale: Tailwind scales are percentages (scale-50 -> 0.5,
    // scale-100 -> 1.0). JavaFX -fx-scale-x/-fx-scale-y expect unitless factors, not px.
    if ("scale".equals(token.prefix)) {
      return formatDecimal(token.scale / 100.0);
    }

    // Special handling for translate-x and translate-y: use signed scale with spacing
    if ("translate".equals(token.prefix)) {
      double[] spacing = themeConfig.spacing();
      int scale = token.scale;
      if (scale >= 0 && scale < spacing.length) {
        int value = token.negative ? -(int) spacing[scale] : (int) spacing[scale];
        return value + "px";
      }
      // Fallback
      int fallback = token.negative ? -(scale * 4) : (scale * 4);
      return fallback + "px";
    }

    double[] spacing = themeConfig.spacing();
    int scale = token.scale;

    if (scale >= 0 && scale < spacing.length) {
      return (int) spacing[scale] + "px";
    }

    // Fallback for scales out of range
    return (scale * 4) + "px";
  }

  /**
   * Formats a decimal value without an exponent and with the shortest representation that keeps
   * one decimal place when needed (e.g. 0.0, 0.1, 0.5, 1.0). Used by opacity/scale resolution so
   * JavaFX receives unitless numbers instead of pixel lengths.
   */
  private static String formatDecimal(double value) {
    if (value == Math.rint(value)) {
      return String.format(Locale.ROOT, "%.1f", value);
    }
    String s = String.format(Locale.ROOT, "%.2f", value);
    if (s.endsWith("0")) {
      s = s.substring(0, s.length() - 1);
    }
    return s;
  }

  private String resolveColor(StyleToken token) {
    Map<String, String[]> colors = themeConfig.colors();
    String[] shades = colors.get(token.colorName);

    if (shades == null || token.shade == null) {
      return null;
    }

    // Map shade to array index
    int[] shadeValues = {50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 950};
    int index = -1;
    for (int i = 0; i < shadeValues.length; i++) {
      if (shadeValues[i] == token.shade) {
        index = i;
        break;
      }
    }

    if (index < 0 || index >= shades.length) {
      return null;
    }

    String colorValue = shades[index];

    // Apply opacity when present: use a literal value for rgba()
    if (token.alpha != null) {
      return applyOpacity(colorValue, token.alpha);
    }

    // Without opacity: return the direct color value (hex or rgb). JavaFX cannot resolve
    // looked-up color references in inline styles, so the concrete value is required for it
    // to be usable as a Paint (otherwise -fx-background-color throws ClassCastException).
    return colorValue;
  }

  private String resolveArbitrary(StyleToken token) {
    // If there's alpha and the arbitrary value is a valid hex color, apply opacity
    if (token.alpha != null
        && io.github.yasmramos.tailwindfx.color.ColorPalette.isValidHex(token.arbitraryVal)) {
      String rgb =
          io.github.yasmramos.tailwindfx.color.ColorPalette.hexToRgbString(token.arbitraryVal);
      if (rgb != null) {
        double opacity = token.alpha / 100.0;
        return "rgba(" + rgb + "," + String.format(Locale.ROOT, "%.2f", opacity) + ")";
      }
    }
    // No alpha, or not a hex color: return the arbitrary value unchanged
    return token.arbitraryVal;
  }

  /**
   * Prefixes whose {@code px} value means one pixel (Tailwind's hairline value): spacing, gaps,
   * insets, dimensions and translations. The value travels through here so every family resolves
   * it the same way; prefixes without a CSS property (insets, margins) still degrade to a style
   * class and are applied programmatically.
   */
  private static final Set<String> HAIRLINE_PREFIXES =
      Set.of(
          "p", "px", "py", "pt", "pr", "pb", "pl",
          "m", "mx", "my", "mt", "mr", "mb", "ml",
          "gap", "gap-x", "gap-y", "space-x", "space-y",
          "top", "right", "bottom", "left", "inset", "inset-x", "inset-y",
          "w", "h", "min-w", "min-h", "max-w", "max-h", "size", "translate");

  private String resolveNamed(StyleToken token) {
    // Tailwind's "px" is the literal value 1px, not a color or a dimension keyword. Without this
    // branch the token stayed unknown and p-px/gap-px/w-px were silent no-ops.
    if ("px".equals(token.namedValue) && HAIRLINE_PREFIXES.contains(token.prefix)) {
      return token.negative ? "-1px" : "1px";
    }
    return propertyMapper.resolveNamedValue(token.prefix, token.namedValue);
  }

  private String applyOpacity(String colorValue, int alpha) {
    // Alpha is 0-100; convert to 0.0-1.0
    double opacity = alpha / 100.0;

    // If it is rgb(), convert to rgba()
    if (colorValue.startsWith("rgb(")) {
      String rgbContent = colorValue.substring(4, colorValue.length() - 1);
      return "rgba(" + rgbContent + "," + String.format(Locale.ROOT, "%.2f", opacity) + ")";
    }

    // If is hex, convert to rgba
    if (colorValue.startsWith("#")) {
      // Simplified: assume 6-digit hex
      if (colorValue.length() == 7) {
        int r = Integer.parseInt(colorValue.substring(1, 3), 16);
        int g = Integer.parseInt(colorValue.substring(3, 5), 16);
        int b = Integer.parseInt(colorValue.substring(5, 7), 16);
        return "rgba("
            + r
            + ","
            + g
            + ","
            + b
            + ","
            + String.format(Locale.ROOT, "%.2f", opacity)
            + ")";
      }
    }

    return colorValue;
  }
}
