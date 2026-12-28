# TailwindFX Examples

Example applications demonstrating TailwindFX capabilities.

## Prerequisites

Use Java 17 or later and Maven 3.8.7 or later. From the repository root,
install the framework and its Maven plugin:

```bash
mvn -DskipTests install
```

## Running Examples

### Dashboard App

From the same repository root, choose one of the following commands.
The first uses the module’s `Launcher` class. The second starts
`DashboardApp` with the JavaFX Maven plugin.

```bash
mvn -P examples -pl examples/tailwindfx-examples compile exec:java
mvn -P examples -pl examples/tailwindfx-examples compile javafx:run
```

## Examples Included

### DashboardApp

A complete dashboard showing various TailwindFX features:

- ✓ Layout builders (HBox, VBox, GridPane)
- ✓ Color utilities (`bg-*`, `text-*`)
- ✓ Spacing utilities (`p-*`, `m-*`, `gap-*`)
- ✓ Shadows and effects
- ✓ Components (cards, badges, buttons, avatars)
- ✓ Form elements (input, checkbox, choice)
- ✓ Dark mode support

## Project Structure

```
examples/tailwindfx-examples/
├── pom.xml
├── README.md
└── src/main/java/tailwindfx/examples/
    ├── Dashboard.java       # Dashboard component
    ├── DashboardApp.java    # Main application
    ├── Launcher.java        # Entry point for exec:java
    └── README.md           # Examples documentation
```

## Creating Your Own Project

Use the [module POM](pom.xml) as a reference. It inherits versions from
the repository parent. For a standalone project, specify the dependency
versions explicitly and configure your own main class. The snippet below uses
the versions installed by the root build in this checkout.

### Example pom.xml

```xml
<project>
    <groupId>com.example</groupId>
    <artifactId>my-app</artifactId>
    <version>1.0.0</version>
    
    <properties>
        <tailwindfx.version>0.1.3</tailwindfx.version>
        <javafx.version>17</javafx.version>
    </properties>
    
    <dependencies>
        <dependency>
            <groupId>io.github.yasmramos</groupId>
            <artifactId>tailwindfx-components</artifactId>
            <version>${tailwindfx.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-controls</artifactId>
            <version>${javafx.version}</version>
        </dependency>
    </dependencies>
</project>
```

## More Information

- Library Documentation: [Developer guide](../../docs/DEVELOPER_GUIDE.md)
- Library README: [TailwindFX](../../README.md)
