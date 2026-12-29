# TailwindFX Maven Plugin

Maven plugin for generating optimized TailwindCSS for JavaFX applications at build time.

## Features

- **Tree-shaking**: Scans your source code and generates only the CSS utilities you actually use
- **Customizable**: Configure which features to include (base styles, colors, utilities)
- **Minification**: Optional CSS minification for production builds
- **Custom Themes**: Support for a custom theme supplied through a `defaultConfig()` factory (see below)

## Installation

Add the plugin to your `pom.xml`:

```xml
<build>
    <plugins>
        <plugin>
            <groupId>io.github.yasmramos</groupId>
            <artifactId>tailwindfx-maven-plugin</artifactId>
            <version>0.1.3</version>
            <executions>
                <execution>
                    <goals>
                        <goal>generate</goal>
                    </goals>
                    <phase>process-resources</phase>
                    <configuration>
                        <!-- Optional configuration -->
                        <outputFileName>tailwindfx-optimized.css</outputFileName>
                        <includeBase>true</includeBase>
                        <includeColors>true</includeColors>
                        <minify>false</minify>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

## Configuration

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `sourceDirectory` | File | `${project.build.sourceDirectory}` | Directory containing source files to scan |
| `outputDirectory` | File | `${project.build.outputDirectory}/css` | Output directory for generated CSS |
| `outputFileName` | String | `tailwindfx-generated.css` | Name of the generated CSS file |
| `includeBase` | boolean | `true` | Include base styles (CSS variables, reset) |
| `includeColors` | boolean | `true` | Include color palette |
| `minify` | boolean | `false` | Minify the generated CSS |
| `themeConfigClass` | String | - | Fully qualified name of a class with a public static `defaultConfig()` method returning a `ThemeConfig` |
| `generateAll` | boolean | `false` | Generate the full utility catalog instead of only the classes found while scanning |
| `safelist` | List<String> | - | Utility classes to always include, whether or not they appear in the scanned sources (also applies with `generateAll`) |

## Usage

### Basic Usage

Run the plugin:

```bash
mvn tailwindfx:generate
```

Or as part of the build lifecycle:

```bash
mvn clean package
```

### Custom Theme Configuration

`ThemeConfig` (`io.github.yasmramos.tailwindfx.theme.ThemeConfig`) is a final class built with its `Builder`; it cannot be extended. Point `themeConfigClass` at your own class exposing a public static `defaultConfig()` method that returns the `ThemeConfig` to use — that is the shape the plugin loads reflectively:

```java
package com.example;

import io.github.yasmramos.tailwindfx.theme.ThemeConfig;

public final class MyThemeConfig {

    private MyThemeConfig() {
    }

    public static ThemeConfig defaultConfig() {
        return new ThemeConfig.Builder()
            // 11 shades, from 50 (lightest) to 950 (darkest)
            .addColor("brand", new String[]{
                "#EFF6FF", "#DBEAFE", "#BFDBFE", "#93C5FD",
                "#60A5FA", "#3B82F6", "#2563EB", "#1D4ED8",
                "#1E40AF", "#1E3A8A", "#172554"
            })
            .build();
    }
}
```

The class must be on the plugin's classpath when the goal runs (for example, declared as a plugin dependency), otherwise the plugin logs a warning and falls back to the default theme.

Configure in pom.xml:

```xml
<configuration>
    <themeConfigClass>com.example.MyThemeConfig</themeConfigClass>
</configuration>
```

## How It Works

1. **Scanning**: The plugin recursively scans `.java` and `.fxml` files in your source directory
2. **Extraction**: Extracts Tailwind class names from strings and annotations
3. **Generation**: Uses TailwindFX's JIT compiler to generate only the necessary CSS
4. **Output**: Writes optimized CSS to the specified output directory

## Benefits

- **Reduced Bundle Size**: Only includes CSS you actually use
- **Faster Load Times**: Smaller CSS files load faster
- **Production Ready**: Minification support for production builds
- **Maintainable**: Automatic updates when you add/remove Tailwind classes

## Requirements

- Maven 3.8.7+ (enforced by the parent POM)
- Java 17+
- TailwindFX 0.1.3

## License

Apache License 2.0
