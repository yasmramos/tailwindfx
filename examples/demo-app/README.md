# TailwindFX Example Project

This is an example project demonstrating how to use TailwindFX with the Maven plugin for build-time CSS generation.

## Prerequisites

- Java 17 or higher
- Maven 3.8.7 or higher

## Building the Example

Run the commands in this guide from the repository root. Install the framework
and Maven plugin first, then compile the example with the examples profile.

```bash
mvn -DskipTests install
mvn -P examples -pl examples/demo-app clean compile
```

This will:
1. Scan your Java and FXML files for Tailwind classes
2. Generate an optimized CSS file at `examples/demo-app/target/classes/css/tailwindfx-generated.css`
3. Compile your application

## Running the Example

```bash
mvn -P examples -pl examples/demo-app javafx:run
```

## Project Structure

```
examples/demo-app/
├── pom.xml                          # Maven configuration with TailwindFX plugin
├── src/main/java/com/example/
│   ├── HelloApplication.java        # Main application class
│   └── HelloController.java         # FXML controller
└── src/main/resources/com/example/
    └── hello-view.fxml              # FXML view with Tailwind classes
```

## Using Tailwind Classes

In Java code:
```java
button.getStyleClass().addAll("bg-blue-500", "text-white", "p-4");
```

In FXML:
```xml
<Button text="Click Me" styleClass="bg-blue-500, text-white, p-4"/>
```

## Plugin Configuration

The module [pom.xml](pom.xml) inherits the plugin version from the parent:

```xml
<plugin>
    <groupId>io.github.yasmramos</groupId>
    <artifactId>tailwindfx-maven-plugin</artifactId>
    <executions>
        <execution>
            <goals>
                <goal>generate</goal>
            </goals>
            <configuration>
                <includeBase>true</includeBase>
                <includeColors>true</includeColors>
                <minify>false</minify>
            </configuration>
        </execution>
    </executions>
</plugin>
```

### Configuration Options

| Option | Default | Description |
|--------|---------|-------------|
| `includeBase` | `true` | Include CSS variables and reset |
| `includeColors` | `true` | Include color palette |
| `minify` | `false` | Minify generated CSS |
| `outputDirectory` | `${project.build.outputDirectory}/css` | Output directory |
| `outputFileName` | `tailwindfx-generated.css` | Output file name |

## Generated CSS

After running `mvn -P examples -pl examples/demo-app compile`, check the generated CSS at:
```
examples/demo-app/target/classes/css/tailwindfx-generated.css
```

This file contains only the Tailwind classes used in your project, resulting in a smaller bundle size.

## Next Steps

1. Add more Tailwind classes to your FXML/Java files
2. Re-run `mvn -P examples -pl examples/demo-app compile` to regenerate CSS
3. Run with `mvn -P examples -pl examples/demo-app javafx:run` to see the changes

## Troubleshooting

**Plugin not found:** Make sure you've installed TailwindFX locally first:
```bash
mvn -DskipTests install
```

**Classes not detected:** Ensure you're using the correct syntax:
- Java: `getStyleClass().addAll("class1", "class2")` or string literals
- FXML: `styleClass="class1, class2"`

**CSS not applied:** Check that `TwInstall.install(scene)` is called in your Application class.
