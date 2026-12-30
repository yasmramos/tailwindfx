package io.github.yasmramos.tailwindfx.maven;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class TailwindCssMojoTest {

  @TempDir Path tempDir;

  @Test
  public void testMojoExecution() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    // Configure temporary directories using reflection (as Maven does)
    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    // Execute the mojo
    assertDoesNotThrow(() -> mojo.execute());

    // Verify that the CSS file was created
    File cssFile = new File(outputDir, "tailwindfx-generated.css");
    assertTrue(cssFile.exists(), "CSS file should exist");
  }

  @Test
  public void testMojoWithSafelist() throws Exception {
    String css = generateFromEmptySource(false, List.of("p-4", "bg-red-500"));

    assertTrue(css.contains(".p-4 {"), "Should include safelisted padding");
    assertTrue(css.contains(".bg-red-500 {"), "Should include the safelisted background");
  }

  @Test
  public void testMojoWithGenerateAll() throws Exception {
    String scanned = generateFromEmptySource(false, List.of());
    String full = generateFromEmptySource(true, List.of());

    assertFalse(scanned.contains(".p-4 {"));
    assertTrue(full.contains(".p-4 {"), "The catalog should include unused utilities");
    assertTrue(full.length() > scanned.length());
  }

  private String generateFromEmptySource(boolean generateAll, List<String> safelist) throws Exception {
    Path source = Files.createDirectories(tempDir.resolve("src"));
    Files.writeString(source.resolve("Empty.java"), "class Empty {}");
    Path output = tempDir.resolve(generateAll ? "all" : "scan");
    TailwindCssMojo mojo = new TailwindCssMojo();
    setField(mojo, "sourceDirectory", source.toFile());
    setField(mojo, "outputDirectory", output.toFile());
    setField(mojo, "generateAll", generateAll);
    setField(mojo, "safelist", safelist);

    mojo.execute();
    return Files.readString(output.resolve("tailwindfx-generated.css"));
  }

  private static void setField(TailwindCssMojo mojo, String name, Object value) throws Exception {
    java.lang.reflect.Field field = TailwindCssMojo.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(mojo, value);
  }

  @Test
  public void testOutputDirectoryCreation() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    File outputDir = tempDir.resolve("new-output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    mojo.execute();

    assertTrue(outputDir.exists(), "Output directory should be created");
    assertTrue(outputDir.isDirectory(), "Should be a directory");
  }

  @Test
  public void testMojoWithCustomOutputFileName() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    java.lang.reflect.Field fileNameField =
        TailwindCssMojo.class.getDeclaredField("outputFileName");
    fileNameField.setAccessible(true);
    fileNameField.set(mojo, "custom-styles.css");

    mojo.execute();

    File cssFile = new File(outputDir, "custom-styles.css");
    assertTrue(cssFile.exists(), "Should create CSS file with custom name");
  }

  @Test
  public void testMojoWithIncludeBaseTrue() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();

    // Create a test file with base classes
    Path testFile = sourceDir.toPath().resolve("Test.java");
    Files.writeString(
        testFile,
        "package test;\n"
            + "public class Test {\n"
            + "  String s = \"p-4 m-2 bg-blue-500\";\n"
            + "}");

    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    java.lang.reflect.Field includeBaseField =
        TailwindCssMojo.class.getDeclaredField("includeBase");
    includeBaseField.setAccessible(true);
    includeBaseField.set(mojo, true);

    mojo.execute();

    File cssFile = new File(outputDir, "tailwindfx-generated.css");
    assertTrue(cssFile.exists(), "Should create CSS file");
    String content = Files.readString(cssFile.toPath());
    assertTrue(content.length() > 0, "Should contain generated CSS when includeBase is true");
  }

  @Test
  public void testGeneratedUtilitiesUseRealLineBreaks() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    Files.writeString(
        sourceDir.toPath().resolve("Test.java"),
        "package test;\n"
            + "import io.github.yasmramos.tailwindfx.TwStyle;\n"
            + "import javafx.scene.Node;\n"
            + "public class Test {\n"
            + "  void init(Node node) {\n"
            + "    TwStyle.apply(node, \"p-4\", \"px-3\", \"bg-blue-500\", \"rounded-lg\","
            + " \"text-sm\", \"shadow-md\");\n"
            + "  }\n"
            + "}");

    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    java.lang.reflect.Field includeBaseField =
        TailwindCssMojo.class.getDeclaredField("includeBase");
    includeBaseField.setAccessible(true);
    includeBaseField.set(mojo, true);

    mojo.execute();

    String content = Files.readString(new File(outputDir, "tailwindfx-generated.css").toPath());

    // Regression: utility rules used to be appended with a literal backslash-n, so every rule was
    // a single physical line and the JavaFX parser failed with "Expected RBRACE", silently
    // dropping the entire utility block.
    assertFalse(content.contains("\\n"), "generated CSS must not contain literal \\n escapes");
    assertTrue(
        content.contains("\n    -fx-"),
        "utility declarations must be emitted on their own indented line");
    assertEquals(
        content.chars().filter(c -> c == '{').count(),
        content.chars().filter(c -> c == '}').count(),
        "generated CSS must have balanced braces");
  }

  @Test
  public void testMojoWithIncludeColors() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    java.lang.reflect.Field includeColorsField =
        TailwindCssMojo.class.getDeclaredField("includeColors");
    includeColorsField.setAccessible(true);
    includeColorsField.set(mojo, true);

    mojo.execute();

    File cssFile = new File(outputDir, "tailwindfx-generated.css");
    assertTrue(cssFile.exists(), "Should create CSS file");
    String content = Files.readString(cssFile.toPath());
    assertTrue(
        content.contains("-color") || content.contains("fill") || content.contains("background"),
        "Should include color definitions when includeColors is true");
  }

  @Test
  public void testMojoWithMinifyEnabled() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();

    // Create a test file with classes to generate CSS using proper TwStyle syntax
    Path testFile = sourceDir.toPath().resolve("Test.java");
    Files.writeString(
        testFile,
        "package test;\n"
            + "import io.github.yasmramos.tailwindfx.TwStyle;\n"
            + "public class Test {\n"
            + "  public void setup() {\n"
            + "    TwStyle.apply(\"p-4 m-2\");\n"
            + "  }\n"
            + "}");

    File outputDir = tempDir.resolve("output").toFile();

    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Field outputField = TailwindCssMojo.class.getDeclaredField("outputDirectory");
    outputField.setAccessible(true);
    outputField.set(mojo, outputDir);

    java.lang.reflect.Field minifyField = TailwindCssMojo.class.getDeclaredField("minify");
    minifyField.setAccessible(true);
    minifyField.set(mojo, true);

    mojo.execute();

    File cssFile = new File(outputDir, "tailwindfx-generated.css");
    assertTrue(cssFile.exists(), "Should create CSS file");
    String content = Files.readString(cssFile.toPath());
    // Minified CSS should have content (non-empty)
    assertTrue(content.length() > 0, "Should generate minified CSS");
  }

  @Test
  public void testConvertToClassCssWithHoverVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    // Use reflection to access private method
    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test hover variant translation: hover:bg-blue-500 → .bg-blue-500:hover
    String result =
        (String) convertMethod.invoke(mojo, "hover:bg-blue-500", "-fx-background-color: #3b82f6;");

    assertTrue(
        result.contains(".bg-blue-500:hover"),
        "Should translate hover: variant to :hover pseudo-class");
    assertTrue(
        result.contains("-fx-background-color: #3b82f6;"), "Should contain the CSS property");
  }

  @Test
  public void testConvertToClassCssWithFocusVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test focus variant translation: focus:ring-2 → .ring-2:focused
    String result =
        (String)
            convertMethod.invoke(
                mojo, "focus:ring-2", "-fx-border-color: #3b82f6; -fx-border-width: 2px;");

    assertTrue(
        result.contains(".ring-2:focused"),
        "Should translate focus: variant to :focused pseudo-class");
  }

  @Test
  public void testConvertToClassCssWithPressedVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test pressed/active variant translation: pressed:bg-red-500 → .bg-red-500:pressed
    String result1 =
        (String) convertMethod.invoke(mojo, "pressed:bg-red-500", "-fx-background-color: #ef4444;");

    assertTrue(
        result1.contains(".bg-red-500:pressed"),
        "Should translate pressed: variant to :pressed pseudo-class");

    String result2 =
        (String) convertMethod.invoke(mojo, "active:bg-red-500", "-fx-background-color: #ef4444;");

    assertTrue(
        result2.contains(".bg-red-500:pressed"),
        "Should translate active: variant to :pressed pseudo-class");
  }

  @Test
  public void testConvertToClassCssWithDisabledVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test disabled variant translation: disabled:opacity-50 → .opacity-50:disabled
    String result = (String) convertMethod.invoke(mojo, "disabled:opacity-50", "-fx-opacity: 0.5;");

    assertTrue(
        result.contains(".opacity-50:disabled"),
        "Should translate disabled: variant to :disabled pseudo-class");
  }

  @Test
  public void testConvertToClassCssWithBreakpointVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test breakpoint variant translation: md:p-4 → .bp-md .p-4
    String result = (String) convertMethod.invoke(mojo, "md:p-4", "-fx-padding: 16px;");

    assertTrue(
        result.contains(".bp-md .p-4"), "Should translate md: variant to .bp-md context selector");
  }

  @Test
  public void testConvertToClassCssWithDarkVariant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test dark variant translation: dark:text-white → .dark .text-white
    String result =
        (String) convertMethod.invoke(mojo, "dark:text-white", "-fx-text-fill: #ffffff;");

    assertTrue(
        result.contains(".dark .text-white"),
        "Should translate dark: variant to .dark context selector");
  }

  @Test
  public void testConvertToClassCssFiltersImportant() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test !important filtering
    String result =
        (String) convertMethod.invoke(mojo, "text-red-500", "-fx-text-fill: #ef4444 !important;");

    assertFalse(
        result.contains("!important"), "Should filter out !important as JavaFX doesn't support it");
    assertFalse(
        result.contains("-fx-text-fill: #ef4444 !important;"),
        "Property with !important should be filtered");
  }

  @Test
  public void testConvertToClassCssWithMultipleVariants() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test multiple variants: lg:hover:w-full → .bp-lg .w-full:hover
    String result = (String) convertMethod.invoke(mojo, "lg:hover:w-full", "-fx-pref-width: 100%;");

    assertTrue(result.contains(".bp-lg"), "Should include breakpoint context");
    assertTrue(result.contains(":hover"), "Should include state pseudo-class");
  }

  @Test
  public void testConvertToClassCssEscapesSpecialCharacters() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method convertMethod =
        TailwindCssMojo.class.getDeclaredMethod("convertToClassCss", String.class, String.class);
    convertMethod.setAccessible(true);

    // Test class with special characters (e.g., arbitrary values in class name)
    String result =
        (String) convertMethod.invoke(mojo, "bg-[#3b82f6]", "-fx-background-color: #3b82f6;");

    // Should handle special characters properly
    assertNotNull(result);
    assertTrue(result.length() > 0, "Should generate valid CSS");
  }

  @Test
  public void testIsValidTailwindClassRejectsJavaIdentifiers() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    // Use reflection to access private method
    java.lang.reflect.Method isValidMethod =
        TailwindCssMojo.class.getDeclaredMethod("isValidTailwindClass", String.class);
    isValidMethod.setAccessible(true);

    // Common Java identifiers that should be rejected
    String[] falsePositives = {
      "String",
      "Stage",
      "Integer",
      "Double",
      "Boolean",
      "Object",
      "Void",
      "printStackTrace",
      "getPadding",
      "setStyle",
      "addClass",
      "removeAll",
      "github",
      "BorderPane",
      "VBox",
      "HBox",
      "Label",
      "Button",
      "10",
      "120",
      "248",
      "class",
      "style",
      "styleClass",
      "id",
      "null",
      "true",
      "false",
      "var",
      "running",
      "created",
      "loaded"
    };

    for (String identifier : falsePositives) {
      Boolean result = (Boolean) isValidMethod.invoke(mojo, identifier);
      assertFalse(result, "Should reject Java identifier: " + identifier);
    }
  }

  @Test
  public void testIsValidTailwindClassAcceptsRealTailwindClasses() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    java.lang.reflect.Method isValidMethod =
        TailwindCssMojo.class.getDeclaredMethod("isValidTailwindClass", String.class);
    isValidMethod.setAccessible(true);

    // Real Tailwind classes that should be accepted
    String[] validClasses = {
      "p-5",
      "p-8",
      "text-2xl",
      "font-bold",
      "bg-gray-50",
      "bg-blue-500",
      "rounded-lg",
      "shadow-md",
      "flex",
      "grid",
      "w-full",
      "h-auto",
      "m-4",
      "mb-2",
      "mt-4",
      "mx-auto",
      "py-2",
      "px-4",
      "border",
      "border-2",
      "gap-4",
      "collapse-item",
      "hover:bg-red-500",
      "focus:ring-2",
      "md:p-4",
      "dark:text-white",
      "rounded",
      "fixed"
    };

    for (String className : validClasses) {
      Boolean result = (Boolean) isValidMethod.invoke(mojo, className);
      assertTrue(result, "Should accept valid Tailwind class: " + className);
    }
  }

  @Test
  public void testScanForTailwindClassesExtractsOnlyFromStrings() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    // Create a test Java file with both real Tailwind classes and false positives
    File sourceDir = tempDir.resolve("src").toFile();
    sourceDir.mkdirs();
    File testFile = tempDir.resolve("src/TestExample.java").toFile();

    String javaContent =
        "package test;\n"
            + "import io.github.yasmramos.tailwindfx.TwStyle;\n"
            + "\n"
            + "public class TestExample {\n"
            + "    private String github = \"repo\";\n"
            + "    private int count = 120;\n"
            + "    \n"
            + "    public void setup() {\n"
            + "        Button btn = new Button();\n"
            + "        TwStyle.apply(btn, \"p-5 bg-blue-500 text-white\");\n"
            + "        btn.getStyleClass().add(\"rounded-lg\");\n"
            + "        btn.getStyleClass().addAll(\"shadow-md\", \"hover:bg-blue-600\");\n"
            + "        printStackTrace(); // Should not be picked up\n"
            + "        Stage stage = new Stage(); // Should not be picked up\n"
            + "    }\n"
            + "}";

    java.nio.file.Files.writeString(testFile.toPath(), javaContent);

    // Use reflection to access private method
    java.lang.reflect.Field sourceField = TailwindCssMojo.class.getDeclaredField("sourceDirectory");
    sourceField.setAccessible(true);
    sourceField.set(mojo, sourceDir);

    java.lang.reflect.Method scanMethod =
        TailwindCssMojo.class.getDeclaredMethod("scanForTailwindClasses", File.class);
    scanMethod.setAccessible(true);

    @SuppressWarnings("unchecked")
    java.util.Set<String> classes = (java.util.Set<String>) scanMethod.invoke(mojo, sourceDir);

    // Should contain real Tailwind classes
    assertTrue(classes.contains("p-5"), "Should extract p-5");
    assertTrue(classes.contains("bg-blue-500"), "Should extract bg-blue-500");
    assertTrue(classes.contains("text-white"), "Should extract text-white");
    assertTrue(classes.contains("rounded-lg"), "Should extract rounded-lg");
    assertTrue(classes.contains("shadow-md"), "Should extract shadow-md");
    assertTrue(classes.contains("hover:bg-blue-600"), "Should extract hover:bg-blue-600");

    // Should NOT contain Java identifiers
    assertFalse(classes.contains("String"), "Should not extract String");
    assertFalse(classes.contains("Stage"), "Should not extract Stage");
    assertFalse(classes.contains("Button"), "Should not extract Button");
    assertFalse(classes.contains("printStackTrace"), "Should not extract printStackTrace");
    assertFalse(classes.contains("github"), "Should not extract github");
    assertFalse(classes.contains("count"), "Should not extract count");
  }

  @Test
  public void testScanForTailwindClassesSplitsFxmlStyleClassTokens() throws Exception {
    TailwindCssMojo mojo = new TailwindCssMojo();

    // FXML styleClass attributes are comma- and whitespace-separated lists
    File fxmlDir = tempDir.resolve("fxml").toFile();
    fxmlDir.mkdirs();
    File fxmlFile = tempDir.resolve("fxml/view.fxml").toFile();
    String fxmlContent =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<VBox xmlns=\"http://javafx.com/javafx/17\" styleClass=\"p-10, bg-gray-100\">\n"
            + "    <Button text=\"Click Me\" "
            + "styleClass=\"bg-blue-500, hover:bg-blue-700, rounded\"/>\n"
            + "</VBox>\n";
    java.nio.file.Files.writeString(fxmlFile.toPath(), fxmlContent);

    java.lang.reflect.Method scanMethod =
        TailwindCssMojo.class.getDeclaredMethod("scanForTailwindClasses", File.class);
    scanMethod.setAccessible(true);

    @SuppressWarnings("unchecked")
    java.util.Set<String> classes = (java.util.Set<String>) scanMethod.invoke(mojo, fxmlDir);

    assertTrue(classes.contains("p-10"), "Should extract p-10 without trailing comma");
    assertTrue(classes.contains("bg-gray-100"), "Should extract bg-gray-100");
    assertTrue(classes.contains("bg-blue-500"), "Should extract bg-blue-500");
    assertTrue(classes.contains("hover:bg-blue-700"), "Should extract hover:bg-blue-700");
    assertTrue(classes.contains("rounded"), "Should extract bare rounded token");
    assertFalse(classes.contains("p-10,"), "Should not keep trailing comma on tokens");
    assertFalse(classes.contains("hover:bg-blue-700,"), "Should not keep comma after variants");
  }
}
