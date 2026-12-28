# Basic TailwindFX Example App

A beginner-friendly example project built with **TailwindFX** and **JavaFX**, demonstrating how to use TailwindFX utility classes to create modern, clean UI interfaces.

---

## Included Examples

| Example | Description |
|---|---|
| **Basic Login Form** | Email, password, login button, forgot password |
| **Basic Dashboard** | Sidebar, stats cards, accordion/collapse sections |

---

## Screenshots

### Login Example
![Login Example](login-example.png)

### Dashboard Example
![Dashboard Example](dashboard-example.png)

---

## Project Structure

```
examples/basic-app/
├── README.md
├── login-example.png
├── dashboard-example.png
├── pom.xml
└── src/main/java/io/github/yasmramos/tailwindfx/examples/
    ├── BasicApp.java
    ├── BasicLoginExample.java
    └── BasicDashboardExample.java
```

---

## Requirements

- Java JDK 17 or higher
- Maven 3.8.7 or higher
- A JavaFX SDK if you prefer to run the examples directly from your IDE

---

## How to Run

### Run with Maven

Run both commands from the repository root. The launcher lets you choose
the login form or the dashboard.

```bash
mvn -DskipTests install
mvn -P examples -pl examples/basic-app compile javafx:run
```

### Run individual examples in your IDE

In IntelliJ IDEA, go to **Run → Edit Configurations → Modify Options → Add VM Options** and paste:

```
--module-path "path/to/javafx-sdk/lib" --add-modules javafx.controls,javafx.fxml
```

Replace `path/to/javafx-sdk/lib` with your actual JavaFX SDK path, for example:
```
--module-path "C:\javafx-sdk-26\lib" --add-modules javafx.controls,javafx.fxml
```

Open either of these files from the repository root:

**Login Example:**
```
examples/basic-app/src/main/java/io/github/yasmramos/tailwindfx/examples/BasicLoginExample.java
```
Right-click → **Run 'BasicLoginExample.main()'**

**Dashboard Example:**
```
examples/basic-app/src/main/java/io/github/yasmramos/tailwindfx/examples/BasicDashboardExample.java
```
Right-click → **Run 'BasicDashboardExample.main()'**

---

## TailwindFX Integration

These examples use TailwindFX the correct way — no inline `setStyle()`:

```java
// Install TailwindFX styles on the scene
TwInstall.install(scene);

// Apply utility classes to nodes
TwStyle.apply(loginButton, "btn-primary", "rounded-lg");
TwStyle.apply(root, "bg-gray-50", "border", "rounded-xl");
TwStyle.apply(title, "text-2xl", "font-bold");
```

---

## Troubleshooting

**JavaFX runtime components are missing**
→ Make sure your VM Options include `--module-path` and `--add-modules javafx.controls,javafx.fxml`

**TailwindFX styles not applying**
→ Confirm `TwInstall.install(scene)` is called after `new Scene(...)` and before `stage.show()`

**Old UI still showing after code changes**
→ Save all files (Ctrl+S), then go to **Build → Rebuild Project**, and re-run

---

## Purpose

This project helps developers:
- Understand how to set up and install TailwindFX
- Learn utility-first styling in JavaFX applications
- See real working examples of login and dashboard layouts
- Use `TwStyle.apply()` instead of traditional inline styles

---

*Part of the [TailwindFX](https://github.com/yasmramos/tailwindfx) open-source project.*
