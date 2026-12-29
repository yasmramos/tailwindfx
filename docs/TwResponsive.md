# TwResponsive Documentation

The `TwResponsive` class is a responsive facade for breakpoint management in TailwindFX. It enables responsive design patterns by monitoring scene/region size changes and applying breakpoint-based styles.

## Overview

`TwResponsive` provides responsive design capabilities by installing breakpoint monitoring on stages or regions. It delegates to `BreakpointManager` for breakpoint detection and `ResponsiveNode` for reactive behavior.

## Key Features

- **Stage-based Monitoring**: Install responsive support on entire stages
- **Region-based Monitoring**: Monitor specific regions for size changes
- **Breakpoint Detection**: Automatic detection of `SM`, `MD`, `LG`, `XL`, `XXL` breakpoints
- **Reactive Updates**: Property-based notifications for breakpoint changes
- **Scene Integration**: Works with JavaFX scenes and stages

## Basic Usage

### Stage-based Responsive Support

```java
// Install responsive support on the scene root of a stage
TwResponsive.on(stage);

// Get the breakpoint manager for the stage
BreakpointManager bpm = TwResponsive.forStage(stage);

// Listen for breakpoint changes (activeBreakpointProperty is a
// ReadOnlyObjectProperty<BreakpointManager.Breakpoint>)
bpm.activeBreakpointProperty().addListener((obs, oldVal, newVal) -> {
    System.out.println("Current breakpoint: " + newVal);

    switch (newVal) {
        case SM: applyMobileLayout(); break;
        case MD: applyTabletLayout(); break;
        case LG: applyDesktopLayout(); break;
        default: break;
    }
});
```

### Region-based Responsive Support

```java
// Install responsive support on a region and declare breakpoint classes
ResponsiveNode.on(region)
    .base("p-4")            // always applied
    .md("p-8")              // applied at >= 768px
    .lg("p-12")             // applied at >= 1024px
    .onBreakpoint(bp -> System.out.println("active width: " + bp))
    .install(region.getScene());
```

### Access Breakpoint Manager

```java
// Get manager for a stage
BreakpointManager manager = TwResponsive.forStage(stage);

// Get the current breakpoint (enum value)
BreakpointManager.Breakpoint currentBp = manager.current();

// Query relative positions
boolean desktop = manager.is(BreakpointManager.Breakpoint.LG);
boolean belowTablet = manager.below(BreakpointManager.Breakpoint.MD);
```

## Advanced Usage

### Conditional Styling

```java
stage.widthProperty().addListener((obs, oldVal, newVal) -> {
    BreakpointManager.Breakpoint bp =
        BreakpointManager.Breakpoint.forWidth(newVal.doubleValue());

    if (bp == BreakpointManager.Breakpoint.SM) {
        // Mobile: stack vertically
        container.setOrientation(Orientation.VERTICAL);
        sidebar.setVisible(false);
    } else if (bp == BreakpointManager.Breakpoint.LG) {
        // Desktop: horizontal layout with sidebar
        container.setOrientation(Orientation.HORIZONTAL);
        sidebar.setVisible(true);
    }
});
```

### Responsive Grid

```java
public void setupResponsiveGrid(GridPane grid, Stage stage) {
    BreakpointManager bpm = TwResponsive.forStage(stage);

    bpm.activeBreakpointProperty().addListener((obs, oldVal, newVal) -> {
        int cols = getColumnsForBreakpoint(newVal);

        // Update grid constraints
        grid.getColumnConstraints().clear();
        for (int i = 0; i < cols; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / cols);
            grid.getColumnConstraints().add(col);
        }

        // Reorganize children
        reorganizeGridChildren(grid, cols);
    });
}

private int getColumnsForBreakpoint(BreakpointManager.Breakpoint breakpoint) {
    switch (breakpoint) {
        case SM: return 1;
        case MD: return 2;
        case LG: return 3;
        case XL:
        case XXL: return 4;
        default: return 1;
    }
}
```

### Responsive Navigation

```java
public class ResponsiveNavigation extends BorderPane {

    private final HBox navLinks;
    private final MenuButton mobileMenu;

    public ResponsiveNavigation() {
        navLinks = new HBox(10);
        mobileMenu = new MenuButton("Menu");

        // Setup links
        navLinks.getChildren().addAll(
            createLink("Home"),
            createLink("About"),
            createLink("Contact")
        );

        // Install responsive monitoring
        TwResponsive.on(this);

        // React to breakpoint changes
        widthProperty().addListener((obs, oldVal, newVal) -> {
            updateNavigation(newVal.doubleValue());
        });
    }

    private void updateNavigation(double width) {
        BreakpointManager.Breakpoint bp =
            BreakpointManager.Breakpoint.forWidth(width);

        if (bp == BreakpointManager.Breakpoint.SM) {
            // Mobile: show hamburger menu
            getLeft().setAll(mobileMenu);
            navLinks.setVisible(false);
        } else {
            // Desktop: show full navigation
            getLeft().setAll(navLinks);
            mobileMenu.setVisible(false);
        }
    }
}
```

## Breakpoint Values

Default TailwindFX breakpoints (enum constants on `BreakpointManager.Breakpoint`):

| Breakpoint | Min Width | CSS class | Typical Device |
|------------|-----------|-----------|----------------|
| `XS` | 0px | — | any |
| `SM` | 640px | `bp-sm` | Large phones |
| `MD` | 768px | `bp-md` | Tablets |
| `LG` | 1024px | `bp-lg` | Laptops |
| `XL` | 1280px | `bp-xl` | Desktops |
| `XXL` | 1536px | `bp-2xl` | Large screens |

## Common Patterns

### Responsive Card Layout

```java
public class ResponsiveCardGrid extends FlowPane {

    public ResponsiveCardGrid() {
        setHgap(16);
        setVgap(16);

        widthProperty().addListener((obs, oldVal, newVal) -> {
            updateCardWidth(newVal.doubleValue());
        });
    }

    private void updateCardWidth(double containerWidth) {
        BreakpointManager.Breakpoint bp =
            BreakpointManager.Breakpoint.forWidth(containerWidth);
        double cardWidth;

        switch (bp) {
            case XS:
            case SM:
                cardWidth = containerWidth - 32; // Full width minus padding
                break;
            case MD:
                cardWidth = (containerWidth - 48) / 2; // 2 columns
                break;
            default:
                cardWidth = (containerWidth - 64) / 3; // 3 columns
        }

        for (Node child : getChildren()) {
            if (child instanceof Region) {
                ((Region) child).setPrefWidth(cardWidth);
            }
        }
    }
}
```

### Responsive Sidebar

```java
public class SidebarLayout extends BorderPane {

    private final VBox sidebar;
    private BreakpointManager.Breakpoint currentBreakpoint = BreakpointManager.Breakpoint.LG;

    public SidebarLayout() {
        sidebar = new VBox(8);
        sidebar.setPrefWidth(256);
        sidebar.getStyleClass().add("bg-gray-800");

        setLeft(sidebar);

        // Monitor width changes
        widthProperty().addListener((obs, oldVal, newVal) -> {
            BreakpointManager.Breakpoint bp =
                BreakpointManager.Breakpoint.forWidth(newVal.doubleValue());
            if (bp != currentBreakpoint) {
                currentBreakpoint = bp;
                updateSidebar(bp);
            }
        });
    }

    private void updateSidebar(BreakpointManager.Breakpoint breakpoint) {
        if (breakpoint == BreakpointManager.Breakpoint.SM
            || breakpoint == BreakpointManager.Breakpoint.MD) {
            // Hide sidebar on mobile/tablet
            sidebar.setVisible(false);
            sidebar.setManaged(false);
        } else {
            // Show sidebar on desktop
            sidebar.setVisible(true);
            sidebar.setManaged(true);
        }
    }
}
```

### Responsive Typography

```java
public void applyResponsiveText(Text text, Stage stage) {
    BreakpointManager bpm = TwResponsive.forStage(stage);

    bpm.activeBreakpointProperty().addListener((obs, oldVal, newVal) -> {
        switch (newVal) {
            case XS:
            case SM:
                text.setFont(Font.font(12));
                break;
            case MD:
                text.setFont(Font.font(14));
                break;
            case LG:
            case XL:
            case XXL:
                text.setFont(Font.font(16));
                break;
        }
    });
}
```

## Container Queries

`TwResponsive`/`BreakpointManager` react to the width of the stage or scene. When a component should react to the space it is actually given — a card in a sidebar versus the same card in the main area — use `io.github.yasmramos.tailwindfx.responsive.ContainerQuery` instead. It watches the width of a container `Region` and adds/removes utility classes on a node as the container crosses breakpoints.

### API

| Member | Purpose |
|--------|---------|
| `ContainerQuery.on(Node)` | Entry point; binds the query to the node whose style classes change |
| `base(String...)` | Classes always applied, at every container width |
| `sm(String...)`, `md(String...)`, `lg(String...)`, `xl(String...)`, `xxl(String...)` | Classes applied while the container is at that breakpoint (640 / 768 / 1024 / 1280 / 1536 px and up). Only the highest matching breakpoint's classes are present; the others are removed |
| `at(double minWidth, String...)` | Custom minimum-width breakpoint. Unlike the named breakpoints, custom classes stack: every `at(...)` whose `minWidth` is met stays applied |
| `onBreakpoint(Consumer<String>)` | Callback with the active breakpoint name: `"base"`, `"sm"`, `"md"`, `"lg"`, `"xl"`, `"xxl"`, or `"custom-<minWidth>"` when a custom breakpoint is the last one matched |
| `install(Region container)` | Starts watching the container's width and applies the current state immediately. Calling it again (for example with a different container) detaches the previous listeners first |
| `detach()` | Removes the width/scene listeners. Also runs automatically when the node or the container leaves the scene |
| `refresh()` | Re-evaluates the container's current width on demand |

All builder methods return the `ContainerQuery`, so calls chain. Blank class names are ignored.

### Example: card grid that follows its container

```java
import io.github.yasmramos.tailwindfx.responsive.ContainerQuery;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;

// grid is the node whose classes change; panel is the Region whose
// width decides the layout (for example the pane the grid sits in).
GridPane grid = new GridPane();
Region panel = new Region(); // your containing pane

ContainerQuery query = ContainerQuery.on(grid)
    .base("grid", "grid-cols-1", "gap-4") // always applied
    .md("grid-cols-2")                    // container >= 768px
    .lg("grid-cols-3")                    // container >= 1024px (replaces md)
    .at(1600, "gap-8")                    // custom: stacks on top at >= 1600px
    .onBreakpoint(bp -> System.out.println("container breakpoint: " + bp));

query.install(panel);
```

Because only the highest named breakpoint applies, repeat anything that must survive into wider layouts in each breakpoint (or put it in `base(...)`, as with `grid` and `gap-4` above).

### Lifecycle

- Call `install(container)` once, after the node and container exist. It applies the classes for the container's current width right away, then on every width change.
- If the node is moved to a different container, call `install(newContainer)` again; the old listeners are removed first.
- Call `detach()` when you are done with the query but the node stays in the scene (for example when reusing the node elsewhere). If the node or container is removed from the scene, detaching happens automatically.
- `refresh()` forces a re-evaluation, for example after changing the container without a width change.

### Container queries vs. the other responsive tools

- `TwResponsive` / `BreakpointManager` (above): driven by stage/scene width — right for whole-window layout.
- `ContainerQuery`: driven by one container `Region`'s width at runtime — right for reusable components whose available space differs from the window's.
- The `@min-*` / `@max-*` tokens (for example `@min-lg:text-xl`) are detection-only: the JIT compiler recognises them and emits a CSS `@container` comment, but nothing in JavaFX evaluates them at runtime. Use `ContainerQuery` for behaviour that must actually change.

## Best Practices

1. **Install Early**: Set up responsive monitoring before showing the stage
2. **Debounce Updates**: Avoid rapid layout changes during resizing
3. **Test All Breakpoints**: Verify UI at each breakpoint size
4. **Graceful Degradation**: Ensure usability at smallest breakpoint
5. **Performance**: Minimize work in breakpoint change listeners

## Performance Considerations

- Breakpoint detection runs on every resize event
- Keep listener logic minimal
- Use property binding where possible instead of listeners
- Consider debouncing for expensive operations

## See Also

- `BreakpointManager` - Core breakpoint detection (`current()`, `is()`, `below()`, `activeBreakpointProperty()`)
- `ResponsiveNode` - Responsive node wrapper (`on(Node)`, `base()`, `md()`, `install(Scene)`)
- `ContainerQuery` - Container-width queries (`on(Node)`, `base()`, `sm()`-`xxl()`, `at(minWidth, ...)`, `install(Region)`, `detach()`) — see [Container Queries](#container-queries) above
- `TwStyle` - Apply breakpoint-specific utilities
- `TwLayout` - Responsive layout utilities
