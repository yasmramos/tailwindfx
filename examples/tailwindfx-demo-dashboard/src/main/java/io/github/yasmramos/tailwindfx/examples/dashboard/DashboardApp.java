/*
 * Copyright 2026 Yasmany Ramos García (yasmramos).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.yasmramos.tailwindfx.examples.dashboard;

import io.github.yasmramos.tailwindfx.TwBatch;
import io.github.yasmramos.tailwindfx.TwConfig;
import io.github.yasmramos.tailwindfx.TwEffect;
import io.github.yasmramos.tailwindfx.TwInstall;
import io.github.yasmramos.tailwindfx.TwMetrics;
import io.github.yasmramos.tailwindfx.TwStyle;
import io.github.yasmramos.tailwindfx.TwTheme;
import io.github.yasmramos.tailwindfx.animation.TwAnimation;
import io.github.yasmramos.tailwindfx.breakpoint.BreakpointManager;
import io.github.yasmramos.tailwindfx.components.TwAccordion;
import io.github.yasmramos.tailwindfx.components.TwTitledPane;
import io.github.yasmramos.tailwindfx.components.TwAlert;
import io.github.yasmramos.tailwindfx.components.TwAvatar;
import io.github.yasmramos.tailwindfx.components.TwBadge;
import io.github.yasmramos.tailwindfx.components.TwButton;
import io.github.yasmramos.tailwindfx.components.TwCard;
import io.github.yasmramos.tailwindfx.components.TwCheckbox;
import io.github.yasmramos.tailwindfx.components.TwDataTable;
import io.github.yasmramos.tailwindfx.components.TwInput;
import io.github.yasmramos.tailwindfx.components.TwProgressBar;
import io.github.yasmramos.tailwindfx.components.TwSelect;
import io.github.yasmramos.tailwindfx.components.TwSpinner;
import io.github.yasmramos.tailwindfx.layout.TwFlexPane;
import io.github.yasmramos.tailwindfx.layout.TwGridPane;
import io.github.yasmramos.tailwindfx.metrics.TailwindFXMetrics;
import io.github.yasmramos.tailwindfx.responsive.ResponsiveNode;
import io.github.yasmramos.tailwindfx.theme.ThemeManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * TailwindFX Demo Dashboard.
 *
 * <p>A JavaFX admin-panel style example that exercises the public API of the framework: JIT
 * utility styling with arbitrary values, AOT generated stylesheet installation, dark mode toggling,
 * responsive breakpoints, pre-built components (buttons, badges, alerts, avatars, forms, data
 * tables, accordion), effects, animations, batched style application and runtime metrics.
 *
 * <p>Run with: {@code mvn -pl examples/tailwindfx-demo-dashboard javafx:run}
 */
public class DashboardApp extends Application {

  /** Simple row record used by the data table demo. */
  private record MetricRow(String name, String value, String trend, String status) {}

  /** Row record used by the transactions table on the dashboard. */
  private record Transaction(String customer, String plan, String amount, String status) {}

  @Override
  public void start(Stage stage) {
    // Global configuration: 4px spacing unit and debug logging for JIT compilation.
    TwConfig.unit(4.0);
    TwConfig.debug(true);
    TwMetrics.setEnabled(true);
    TailwindFXMetrics.instance().setEnabled(true);

    BorderPane root = new BorderPane();
    TwStyle.apply(root, "bg-gray-100", "dark:bg-gray-900");

    Scene scene = new Scene(root, 1280, 800);

    // Install base runtime styles plus the AOT generated stylesheet (build-time CSS).
    TwInstall.install(scene);
    TwInstall.installGenerated(scene, "css/tailwindfx-generated.css");
    TwInstall.installGenerated(scene, "/tailwindfx-components.css");

    // The sidebar runs the full height of the window; the header spans only the content column.
    BorderPane shell = new BorderPane();
    TwStyle.apply(shell, "bg-gray-100", "dark:bg-gray-900");
    shell.setTop(buildHeader(scene));
    shell.setCenter(buildMainArea(stage, scene));

    root.setLeft(buildSidebar());
    root.setCenter(shell);

    stage.setTitle("TailwindFX Demo Dashboard");
    stage.setScene(scene);
    stage.show();

    // Keep the search field unfocused on startup so its placeholder stays visible.
    Platform.runLater(
        () -> {
          mainScroll.setFocusTraversable(true);
          mainScroll.requestFocus();
        });

    // Entrance animation for the whole dashboard.
    TwAnimation.fadeIn(root, TwAnimation.SLOW).play();
  }

  // ---------------------------------------------------------------------------------------------
  // Sidebar
  // ---------------------------------------------------------------------------------------------

  /** Builds the left sidebar using an arbitrary JIT value ({@code w-[240px]}) for the width. */
  private VBox buildSidebar() {
    // Brand row with a version pill badge.
    Label brand = new Label("⚡ TailwindFX");
    TwStyle.apply(brand, "text-xl", "font-bold", "text-white");
    HBox brandRow = new HBox(8, brand, TwBadge.pill("v0.1.2", "indigo"));
    TwStyle.apply(brandRow, "items-center", "mb-4");

    // Section caption above the navigation.
    Label menuLabel = new Label("MENU");
    TwStyle.apply(menuLabel, "text-xs", "text-gray-500", "px-3", "mb-1");

    String[][] items = {
      {"📊", "Dashboard"},
      {"📈", "Analytics"},
      {"👥", "Customers"},
      {"🛒", "Orders"},
      {"⚙️", "Settings"}
    };
    VBox nav = new VBox(4);
    for (int i = 0; i < items.length; i++) {
      Label item = new Label(items[i][0] + "   " + items[i][1]);
      // A single p-* keeps both axes: axis utilities reset the sides they do not name (#266).
      if (i == 0) {
        // Active item: indigo accent; hover lightens the accent instead of replacing it.
        TwStyle.apply(
            item,
            "p-2",
            "rounded-md",
            "text-sm",
            "bg-indigo-600",
            "text-white",
            "hover:bg-indigo-500");
      } else {
        // Hover variants demonstrate state prefixes.
        TwStyle.apply(
            item,
            "p-2",
            "rounded-md",
            "text-sm",
            "text-gray-300",
            "hover:bg-gray-800",
            "hover:text-white");
      }
      nav.getChildren().add(item);
    }

    // Hairline divider (arbitrary JIT height) above the user profile.
    Region divider = new Region();
    TwStyle.apply(divider, "h-[1px]", "bg-gray-800");

    // User profile pinned to the bottom of the sidebar.
    TwAvatar profileAvatar = indigoAvatar("yr", "sm");
    Label name = new Label("Yasmany Ramos");
    TwStyle.apply(name, "text-sm", "font-semibold", "text-white");
    Label role = new Label("Administrator");
    TwStyle.apply(role, "text-xs", "text-gray-500");
    HBox profile = new HBox(8, profileAvatar, new VBox(0, name, role));
    TwStyle.apply(profile, "items-center");

    VBox bottom = new VBox(12, divider, buildStorageWidget(), profile);

    // Flexible gap keeps the usage widget and the profile pinned to the bottom of the sidebar.
    Region flex = new Region();
    VBox.setVgrow(flex, Priority.ALWAYS);

    VBox sidebar = new VBox(8, brandRow, menuLabel, nav, flex, bottom);
    // Arbitrary value w-[240px] demonstrates JIT bracket syntax alongside standard tokens.
    TwStyle.apply(sidebar, "w-[240px]", "bg-gray-900", "dark:bg-gray-950", "text-white", "p-4");
    return sidebar;
  }

  /** Small usage widget pinned above the profile so the sidebar does not end in empty space. */
  private VBox buildStorageWidget() {
    Label title = new Label("Storage");
    TwStyle.apply(title, "text-xs", "text-gray-400");

    Label value = new Label("72% of 20 GB");
    TwStyle.apply(value, "text-xs", "font-semibold", "text-gray-200");

    Region track = new Region();
    TwStyle.apply(track, "h-1", "rounded-full", "bg-gray-700");
    Region fill = new Region();
    TwStyle.apply(fill, "h-1", "rounded-full", "bg-indigo-500");

    StackPane bar = new StackPane(track, fill);
    StackPane.setAlignment(fill, Pos.CENTER_LEFT);
    fill.prefWidthProperty().bind(bar.widthProperty().multiply(0.72));
    fill.maxWidthProperty().bind(bar.widthProperty().multiply(0.72));

    VBox box = new VBox(6, title, bar, value);
    TwStyle.apply(box, "p-3", "rounded-lg", "bg-gray-800");
    return box;
  }

  // ---------------------------------------------------------------------------------------------
  // Header with dark mode toggle
  // ---------------------------------------------------------------------------------------------

  /** Builds the top header bar including search, the dark mode toggle and the user avatar. */
  private HBox buildHeader(Scene scene) {
    // Stacked headings give the title a clear hierarchy over the subtitle.
    Label title = new Label("Admin Dashboard");
    TwStyle.apply(title, "text-2xl", "font-bold", "text-gray-900", "dark:text-white");

    Label subtitle = new Label("JIT utilities · AOT stylesheet · responsive · theming");
    TwStyle.apply(subtitle, "text-sm", "text-gray-500", "dark:text-gray-400");
    VBox headings = new VBox(2, title, subtitle);

    // Search box styled with an arbitrary JIT width value.
    TwInput search = TwInput.withPlaceholder("🔍 Search anything…");
    TwStyle.apply(search, "w-[260px]", "text-sm");
    search.setMaxWidth(Region.USE_PREF_SIZE);

    TwButton darkToggle = TwButton.outline("🌙 Toggle Dark Mode");
    darkToggle.setOnAction(
        e -> {
          // Toggles the "dark" class on the scene root and applies dark tokens (dark:* variants).
          ThemeManager.toggle(scene);
        });

    TwButton refresh = TwButton.primary("Refresh");
    refresh.setOnAction(e -> refreshMetricsCard());

    TwAvatar.TwAvatarWithStatus me =
        TwAvatar.withStatus(indigoAvatar("yr", "sm"), true);

    HBox actions = new HBox(8, search, darkToggle, refresh, me);
    TwStyle.apply(actions, "items-center");

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    HBox header = new HBox(12, headings, spacer, actions);
    TwStyle.apply(
        header,
        "bg-white",
        "dark:bg-gray-800",
        "border-b",
        "border-gray-200",
        "shadow-sm",
        "items-center",
        "p-4");
    return header;
  }

  // ---------------------------------------------------------------------------------------------
  // Main content area
  // ---------------------------------------------------------------------------------------------

  private ScrollPane mainScroll;
  private TwGridPane kpiGrid;
  private TwGridPane overviewGrid;
  private TwGridPane galleryGrid;
  private TwCard metricsCard;
  private Label metricsLabel;

  /** Builds the scrollable main area: KPI row, dashboard rows and the component gallery. */
  private VBox buildMainArea(Stage stage, Scene scene) {
    // KPI stat cards row.
    kpiGrid = TwGridPane.create().cols(4).gap(16).build();
    kpiGrid
        .getChildren()
        .addAll(
            statCard("💰", "Revenue", "$48,210", "+12.4%", true),
            statCard("🛒", "Orders", "1,284", "+8.1%", true),
            statCard("👥", "Users", "9,342", "+3.1%", true),
            statCard("📈", "Conversion", "3.42%", "-0.4%", false));

    // Dashboard rows: a wide chart next to a breakdown, then a table next to notifications.
    overviewGrid = TwGridPane.create().cols(3).gap(16).build();
    TwCard revenue = buildRevenueCard();
    TwGridPane.setColSpan(revenue, 2);
    TwCard transactions = buildTransactionsCard();
    TwGridPane.setColSpan(transactions, 2);
    overviewGrid
        .getChildren()
        .addAll(revenue, buildTrafficCard(), transactions, buildNotificationsCard());

    // Component gallery, kept below the first screen so the dashboard reads as a real app.
    // Masonry instead of auto-flow: a fixed grid stretches every card in a row to the tallest
    // one, so the short cards (Badges, Effects) render as half-empty boxes.
    galleryGrid = TwGridPane.create().masonry(2).gap(16).build();
    galleryGrid.getChildren().addAll(buildButtonsCard(), buildBadgesCard(), buildAvatarsCard());
    galleryGrid.getChildren().addAll(buildFormCard(), buildAccordionCard(), buildEffectsCard());
    galleryGrid.getChildren().addAll(buildDataCard(), buildUtilitiesCard(), buildMetricsCard());

    for (javafx.scene.Node child : kpiGrid.getChildren()) {
      TwAnimation.fadeIn(child, TwAnimation.NORMAL).play();
    }
    for (javafx.scene.Node child : overviewGrid.getChildren()) {
      TwAnimation.fadeIn(child, TwAnimation.NORMAL).play();
    }

    VBox content =
        new VBox(
            16,
            kpiGrid,
            overviewGrid,
            sectionHeading("Component gallery"),
            galleryGrid);
    TwStyle.apply(content, "p-6");

    mainScroll = new ScrollPane(content);
    mainScroll.setFitToWidth(true);
    mainScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    TwStyle.apply(mainScroll, "bg-transparent");
    VBox.setVgrow(mainScroll, Priority.ALWAYS);

    // Responsive: switch grid columns depending on window width via BreakpointManager.
    BreakpointManager bp = BreakpointManager.attach(stage);
    applyResponsiveColumns(bp.current());
    bp.activeBreakpointProperty()
        .addListener(
            (obs, oldBp, newBp) -> {
              if (newBp != null) {
                applyResponsiveColumns(newBp);
              }
            });

    // Declarative responsive styling of the grid container itself.
    // ResponsiveNode.Builder can be configured before the node is attached to a Scene,
    // and Breakpoint#minWidth is a public field holding the breakpoint width in px.
    ResponsiveNode.on(galleryGrid)
        .at((int) BreakpointManager.BP.SM.minWidth, "gap-2")
        .at((int) BreakpointManager.BP.LG.minWidth, "gap-4")
        .install(scene);

    return contentWrapper(mainScroll);
  }

  private VBox contentWrapper(Region center) {
    VBox box = new VBox(center);
    VBox.setVgrow(center, Priority.ALWAYS);
    return box;
  }

  /** Adjusts the number of grid columns based on the active breakpoint. */
  private void applyResponsiveColumns(BreakpointManager.Breakpoint bp) {
    switch (bp) {
      case XS -> {
        kpiGrid.cols(1);
        overviewGrid.cols(1);
        galleryGrid.cols(1);
      }
      case SM -> {
        kpiGrid.cols(2);
        overviewGrid.cols(1);
        galleryGrid.cols(1);
      }
      case MD -> {
        kpiGrid.cols(2);
        overviewGrid.cols(2);
        galleryGrid.cols(2);
      }
      case LG -> {
        kpiGrid.cols(4);
        overviewGrid.cols(3);
        galleryGrid.cols(2);
      }
      default -> {
        kpiGrid.cols(4);
        overviewGrid.cols(3);
        galleryGrid.cols(2);
      }
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Section: dashboard rows
  // ---------------------------------------------------------------------------------------------

  /** Monthly revenue bars; each bar is sized with a JIT arbitrary height value. */
  private TwCard buildRevenueCard() {
    Label value = new Label("$48,210");
    TwStyle.apply(value, "text-2xl", "font-bold", "text-gray-900", "dark:text-white");
    Label caption = new Label("Revenue this month, up from $42,880 in November");
    TwStyle.apply(caption, "text-xs", "text-gray-500", "dark:text-gray-400");

    HBox chart = new HBox(10);
    chart.setAlignment(Pos.BOTTOM_CENTER);
    chart.setPrefHeight(160);
    String[] months = {"J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D"};
    int[] heights = {50, 66, 56, 82, 70, 96, 84, 110, 96, 122, 106, 140};
    for (int i = 0; i < heights.length; i++) {
      int height = heights[i];
      boolean current = i == heights.length - 1;
      Region bar = new Region();
      TwStyle.apply(
          bar,
          "h-[" + height + "px]",
          "rounded-t",
          current ? "bg-indigo-600" : "bg-indigo-200",
          current ? "dark:bg-indigo-500" : "dark:bg-indigo-800",
          "hover:bg-indigo-400");
      bar.setMinHeight(height);
      bar.setPrefHeight(height);
      bar.setMaxHeight(height);
      bar.setMaxWidth(Double.MAX_VALUE);

      Label month = new Label(months[i]);
      TwStyle.apply(month, "text-xs", "text-gray-400");

      VBox column = new VBox(6, bar, month);
      column.setAlignment(Pos.BOTTOM_CENTER);
      column.setMaxWidth(Double.MAX_VALUE);
      HBox.setHgrow(column, Priority.ALWAYS);
      chart.getChildren().add(column);
    }

    VBox body = new VBox(4, value, caption, chart);
    TwCard card = card("Revenue overview", TwBadge.pill("+12.4%", "green"), body);
    card.setMinHeight(300);
    card.setPrefHeight(300);
    return card;
  }

  /** Traffic breakdown with one progress bar per source. */
  private TwCard buildTrafficCard() {
    VBox rows =
        new VBox(
            16,
            trafficRow("Direct", 0.42, "bg-indigo-500"),
            trafficRow("Organic search", 0.28, "bg-emerald-500"),
            trafficRow("Referral", 0.18, "bg-amber-500"),
            trafficRow("Social", 0.12, "bg-purple-500"));
    Label footer = new Label("12,480 sessions this month");
    TwStyle.apply(footer, "text-xs", "text-gray-500", "dark:text-gray-400");

    Region flex = new Region();
    VBox.setVgrow(flex, Priority.ALWAYS);

    VBox body = new VBox(16, rows, flex, footer);
    TwCard card = card("Traffic sources", null, body);
    card.setMinHeight(300);
    card.setPrefHeight(300);
    return card;
  }

  private VBox trafficRow(String source, double share, String colorClass) {
    Region dot = new Region();
    TwStyle.apply(dot, "rounded-full", colorClass);
    dot.setMinSize(8, 8);
    dot.setPrefSize(8, 8);
    dot.setMaxSize(8, 8);

    Label name = new Label(source);
    TwStyle.apply(name, "text-sm", "text-gray-700", "dark:text-gray-300");

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    Label percent = new Label(Math.round(share * 100) + "%");
    TwStyle.apply(percent, "text-sm", "font-semibold", "text-gray-900", "dark:text-white");

    HBox header = new HBox(8, dot, name, spacer, percent);
    TwStyle.apply(header, "items-center");

    Region track = new Region();
    TwStyle.apply(track, "rounded-full", "bg-gray-100", "dark:bg-gray-700");
    Region fill = new Region();
    TwStyle.apply(fill, "rounded-full", colorClass);

    StackPane bar = new StackPane(track, fill);
    StackPane.setAlignment(fill, Pos.CENTER_LEFT);
    fill.prefWidthProperty().bind(bar.widthProperty().multiply(share));
    fill.maxWidthProperty().bind(bar.widthProperty().multiply(share));
    bar.setMinHeight(6);
    bar.setPrefHeight(6);
    bar.setMaxHeight(6);

    return new VBox(8, header, bar);
  }

  /** Recent transactions rendered as a compact list with avatar, amount and status pill. */
  private TwCard buildTransactionsCard() {
    VBox rows =
        new VBox(
            0,
            transactionRow("Acme Corp", "Enterprise", "$1,240.00", "Paid", "green", true),
            transactionRow("Globex", "Team", "$480.00", "Paid", "green", true),
            transactionRow("Initech", "Team", "$480.00", "Pending", "yellow", true),
            transactionRow("Umbrella", "Starter", "$96.00", "Refunded", "gray", false));

    TwCard card = card("Recent transactions", linkButton("View all"), rows);
    card.setMinHeight(236);
    card.setPrefHeight(236);
    return card;
  }

  /** One transaction line: initials tile, customer and plan, amount and status pill. */
  private HBox transactionRow(
      String customer, String plan, String amount, String status, String tone, boolean divider) {
    Label initial = new Label(customer.substring(0, 1));
    TwStyle.apply(initial, "text-sm", "font-semibold", "text-indigo-700", "dark:text-indigo-300");

    StackPane avatar = new StackPane(initial);
    TwStyle.apply(avatar, "rounded-full", "bg-indigo-100", "dark:bg-indigo-900");
    avatar.setMinSize(28, 28);
    avatar.setPrefSize(28, 28);
    avatar.setMaxSize(28, 28);

    Label name = new Label(customer);
    TwStyle.apply(name, "text-sm", "font-semibold", "text-gray-900", "dark:text-white");
    Label planLabel = new Label(plan);
    TwStyle.apply(planLabel, "text-xs", "text-gray-500", "dark:text-gray-400");
    VBox who = new VBox(0, name, planLabel);

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    Label value = new Label(amount);
    TwStyle.apply(value, "text-sm", "font-semibold", "text-gray-900", "dark:text-white");

    HBox row = new HBox(12, avatar, who, spacer, value, TwBadge.pill(status, tone));
    TwStyle.apply(row, "items-center", "py-1");
    if (divider) {
      TwStyle.apply(row, "border-b", "border-gray-100", "dark:border-gray-700");
    }
    return row;
  }

  /** Lightweight text link used in card headers. */
  private Label linkButton(String text) {
    Label link = new Label(text + " →");
    TwStyle.apply(link, "text-sm", "font-semibold", "text-indigo-600", "dark:text-indigo-400");
    return link;
  }

  /** Muted caption used under effect samples. */
  private Label caption(String text) {
    Label label = new Label(text);
    TwStyle.apply(label, "text-xs", "text-gray-500", "dark:text-gray-400");
    return label;
  }

  /**
   * Indigo avatar. {@code TwAvatar} only ships colour classes for six families (#264), so the
   * palette colour is applied as a utility until the component covers the whole palette.
   */
  private TwAvatar indigoAvatar(String initials, String size) {
    TwAvatar avatar = TwAvatar.create(initials, "indigo", size);
    TwStyle.apply(avatar, "bg-indigo-500");
    return avatar;
  }

  /** Notifications column built from TwAlert variants. */
  private TwCard buildNotificationsCard() {
    VBox list =
        new VBox(
            8,
            TwAlert.info("Deployment #128 finished in 42 s."),
            TwAlert.success("Nightly backup verified."),
            TwAlert.warning("Storage at 72% of the plan."));
    TwCard card = card("Notifications", TwBadge.pill("3 new", "indigo"), list);
    card.setMinHeight(236);
    card.setPrefHeight(236);
    return card;
  }

  // ---------------------------------------------------------------------------------------------
  // Section: KPI stat cards
  // ---------------------------------------------------------------------------------------------

  /** Builds one KPI stat card: icon tile, label, headline value and trend line. */
  private TwCard statCard(String glyph, String label, String value, String delta, boolean up) {
    StackPane tile = statTile(glyph);

    Label lbl = new Label(label);
    TwStyle.apply(lbl, "text-sm", "text-gray-500", "dark:text-gray-400");
    Label val = new Label(value);
    TwStyle.apply(val, "text-xl", "font-bold", "text-gray-900", "dark:text-white");
    VBox texts = new VBox(0, lbl, val);

    HBox top = new HBox(12, tile, texts);
    TwStyle.apply(top, "items-center");

    Label trend = new Label((up ? "▲ " : "▼ ") + delta + " vs last month");
    TwStyle.apply(
        trend,
        "text-xs",
        "font-semibold",
        up ? "text-green-600" : "text-red-600",
        up ? "dark:text-green-400" : "dark:text-red-400");

    VBox body = new VBox(6, top, trend);
    TwStyle.apply(body, "p-0");

    TwCard card = new TwCard();
    card.setBody(body);
    TwStyle.apply(
        card,
        "bg-white",
        "dark:bg-gray-800",
        "rounded-xl",
        "shadow-sm",
        "border",
        "border-gray-200",
        "dark:border-gray-700",
        "p-4",
        "hover:shadow-md");
    return card;
  }

  /** Section caption rendered above the component gallery. */
  private Label sectionHeading(String text) {
    Label label = new Label(text.toUpperCase());
    TwStyle.apply(label, "text-xs", "font-semibold", "text-gray-400", "mt-6");
    return label;
  }

  /**
   * Card shell shared by the dashboard widgets: a title row with an optional trailing node plus a
   * body with no extra padding.
   */
  private TwCard card(String title, javafx.scene.Node trailing, javafx.scene.Node body) {
    Label titleLabel = new Label(title);
    TwStyle.apply(titleLabel, "text-base", "font-semibold", "text-gray-900", "dark:text-white");

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    HBox header = new HBox(8, titleLabel, spacer);
    TwStyle.apply(header, "items-center", "pb-2");
    if (trailing != null) {
      header.getChildren().add(trailing);
    }

    // .tw-card-content adds vertical padding; the widgets space their own content.
    TwStyle.apply(body, "p-0");

    TwCard card = new TwCard();
    card.setHeader(header);
    card.setBody(body);
    TwStyle.apply(
        card,
        "bg-white",
        "dark:bg-gray-800",
        "rounded-xl",
        "shadow-sm",
        "border",
        "border-gray-200",
        "dark:border-gray-700",
        "p-4",
        "gap-2");
    return card;
  }

  /** Creates the rounded 36x36 icon tile shared by the KPI stat cards. */
  private StackPane statTile(String glyph) {
    Label g = new Label(glyph);
    TwStyle.apply(g, "text-lg", "text-indigo-600", "dark:text-indigo-400");
    StackPane tile = new StackPane(g);
    TwStyle.apply(tile, "rounded-lg", "bg-indigo-100", "dark:bg-indigo-900");
    tile.setMinSize(36, 36);
    tile.setPrefSize(36, 36);
    tile.setMaxSize(36, 36);
    return tile;
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Buttons
  // ---------------------------------------------------------------------------------------------

  private TwCard buildButtonsCard() {
    TwFlexPane variants = TwFlexPane.row().wrap(true).gap(8);
    variants
        .getChildren()
        .addAll(
            TwButton.primary("Primary"),
            TwButton.secondary("Secondary"),
            TwButton.outline("Outline"),
            TwButton.ghost("Ghost"));

    TwFlexPane states = TwFlexPane.row().wrap(true).gap(8);
    states
        .getChildren()
        .addAll(
            TwButton.danger("Danger"),
            TwButton.success("Success"),
            TwButton.primary("Indigo", "indigo"),
            TwButton.primary("Green", "green"));

    TwFlexPane extra = TwFlexPane.row().wrap(true).gap(8);
    extra
        .getChildren()
        .addAll(
            TwButton.outline("Blue", "blue"),
            TwButton.icon("★", "Favourites", "indigo"));

    VBox box = new VBox(10, variants, states, extra);
    return wrapCard("Buttons", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Badges
  // ---------------------------------------------------------------------------------------------

  private TwCard buildBadgesCard() {
    TwFlexPane row = TwFlexPane.row().wrap(true).gap(8);
    row.getChildren()
        .addAll(
            TwBadge.create("New"),
            TwBadge.create("Info", "blue"),
            TwBadge.pill("Pill"),
            TwBadge.pill("Pill green", "green"),
            TwBadge.outline("Outline"),
            TwBadge.dot("Online", "green"),
            TwBadge.dot("Busy", "red"));
    return wrapCard("Badges", row);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Alerts
  // ---------------------------------------------------------------------------------------------

  private TwCard buildAlertsCard() {
    VBox box =
        new VBox(
            8,
            TwAlert.info("Heads up! This is an informational alert."),
            TwAlert.success("Your profile has been saved."),
            TwAlert.warning("Your trial expires in 3 days."),
            TwAlert.error("Something went wrong while loading data."));
    return wrapCard("Alerts", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Avatars
  // ---------------------------------------------------------------------------------------------

  private TwCard buildAvatarsCard() {
    TwFlexPane sizes = TwFlexPane.row().wrap(true).gap(8);
    sizes
        .getChildren()
        .addAll(
            TwAvatar.create("xs", "blue", "xs"),
            TwAvatar.create("sm", "green", "sm"),
            TwAvatar.create("md", "purple", "md"),
            TwAvatar.create("lg", "red", "lg"),
            TwAvatar.create("xl", "indigo", "xl"));

    TwAvatar a1 = TwAvatar.create("jr", "blue", "md");
    TwAvatar a2 = TwAvatar.create("ak", "green", "md");
    TwAvatar a3 = TwAvatar.create("ms", "purple", "md");
    TwAvatar.TwAvatarGroup group = TwAvatar.group(a1, a2, a3);

    TwAvatar single = TwAvatar.create("yd", "red", "lg");
    TwAvatar.TwAvatarWithStatus online = TwAvatar.withStatus(single, true);

    HBox row2 = new HBox(16, group, online);
    row2.setStyle("-fx-alignment: center-left;");

    VBox box = new VBox(12, sizes, row2);
    return wrapCard("Avatars", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Form
  // ---------------------------------------------------------------------------------------------

  private TwCard buildFormCard() {
    TwInput name = new TwInput("Full name");
    TwInput email = TwInput.withPlaceholder("you@example.com");
    TwInput secret = TwInput.password();
    secret.setPromptText("Password");

    var role = TwSelect.comboBox("Admin", "Editor", "Viewer");
    role.setPromptText("Role");

    TwCheckbox terms = TwCheckbox.create("Accept terms");
    TwCheckbox newsletter = TwCheckbox.checked("Subscribe to newsletter", true);

    VBox box = new VBox(10, name, email, secret, role, terms, newsletter);
    return wrapCard("Form", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Data (progress, spinner, table)
  // ---------------------------------------------------------------------------------------------

  private TwCard buildDataCard() {
    TwProgressBar cpu = new TwProgressBar(0.72);
    TwProgressBar mem = TwProgressBar.success(0.45);
    TwProgressBar disk = TwProgressBar.warning(0.88);
    TwProgressBar net = TwProgressBar.error(0.95);

    var spinnerSmall = TwSpinner.small();
    var spinnerLarge = TwSpinner.largeColored("blue");
    HBox spinners = new HBox(12, spinnerSmall, spinnerLarge);
    spinners.setStyle("-fx-alignment: center-left;");

    TwDataTable<MetricRow> table =
        TwDataTable.<MetricRow>of(MetricRow.class)
            .column("Metric", MetricRow::name)
            .column("Value", MetricRow::value)
            .column("Trend", MetricRow::trend)
            .column("Status", MetricRow::status)
            .searchable(false)
            .style("text-sm")
            .build();
    table.getStyleClass().add("table-compact");
    table.setPrefHeight(168);
    table.setItems(
        java.util.List.of(
            new MetricRow("Revenue", "$48,210", "+12.4%", "up"),
            new MetricRow("Active users", "9,342", "+3.1%", "up"),
            new MetricRow("Bounce rate", "38.2%", "-1.8%", "down"),
            new MetricRow("Avg. session", "4m 12s", "+0.6%", "flat")));

    VBox box = new VBox(10, cpu, mem, disk, net, spinners, table);
    return wrapCard("Data", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Accordion
  // ---------------------------------------------------------------------------------------------

  private TwCard buildAccordionCard() {
    Label c1 = new Label("All widgets follow Tailwind utility semantics.");
    Label c2 = new Label("Colors, spacing and typography map to design tokens.");
    Label c3 = new Label("Use dark:* variants for theme-aware styling.");
    TwAccordion accordion =
        new TwAccordion(
            new TwTitledPane("Design system", new VBox(c1)),
            new TwTitledPane("Tokens", new VBox(c2)),
            new TwTitledPane("Theming", new VBox(c3)));
    return wrapCard("Accordion", accordion);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Style utilities
  // ---------------------------------------------------------------------------------------------

  private TwCard buildUtilitiesCard() {
    Label heading = new Label("text-xl font-bold");
    TwStyle.apply(heading, "text-xl", "font-bold", "text-indigo-600", "dark:text-indigo-400");

    Label colors = new Label("bg-blue-500 text-white p-2 rounded-md");
    TwStyle.apply(colors, "bg-blue-500", "text-white", "p-2", "rounded-md");

    Label shadow = new Label("shadow-lg rounded-lg bg-white p-2");
    TwStyle.apply(shadow, "shadow-lg", "rounded-lg", "bg-white", "p-2", "text-gray-700");

    Label hover = new Label("hover:bg-red-500 focus:bg-green-500 p-2 rounded");
    TwStyle.apply(hover, "p-2", "rounded", "bg-gray-200", "hover:bg-red-500");

    Label jit = new Label("w-[180px] bg-[#7c3aed]");
    TwStyle.apply(jit, "w-[180px]", "bg-[#7c3aed]", "text-white", "p-2", "rounded");

    Label margin = new Label("m-4 p-2 bg-yellow-200 rounded");
    TwStyle.apply(margin, "m-4", "p-2", "bg-yellow-200", "rounded", "text-gray-800");

    VBox box = new VBox(10, heading, colors, shadow, hover, jit, margin);
    return wrapCard("Style Utilities", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: Effects & animation
  // ---------------------------------------------------------------------------------------------

  private TwCard buildEffectsCard() {
    // Effects are applied to solid samples so the label stays readable next to them.
    Region blurred = new Region();
    TwStyle.apply(blurred, "rounded-lg", "bg-purple-500");
    blurred.setMinSize(72, 40);
    blurred.setPrefSize(72, 40);
    blurred.setMaxSize(72, 40);
    TwEffect.backdropBlur(blurred, 8);

    Region gray = new Region();
    TwStyle.apply(gray, "rounded-lg", "bg-pink-500");
    gray.setMinSize(72, 40);
    gray.setPrefSize(72, 40);
    gray.setMaxSize(72, 40);
    TwEffect.grayscale(gray);

    VBox blurSample = new VBox(6, blurred, caption("backdropBlur(8)"));
    VBox graySample = new VBox(6, gray, caption("grayscale()"));

    TwButton pulseBtn = TwButton.primary("Pulse me");
    pulseBtn.setOnAction(e -> TwAnimation.pulse(pulseBtn).cycleCount(3).play());

    TwButton scaleBtn = TwButton.secondary("Scale in");
    scaleBtn.setOnAction(e -> TwAnimation.scaleIn(scaleBtn).play());

    TwButton slideBtn = TwButton.outline("Slide up");
    slideBtn.setOnAction(e -> TwAnimation.slideUp(slideBtn).play());

    TwFlexPane row = TwFlexPane.row().wrap(true).gap(16);
    row.getChildren().addAll(blurSample, graySample);
    TwFlexPane btns = TwFlexPane.row().wrap(true).gap(8);
    btns.getChildren().addAll(pulseBtn, scaleBtn, slideBtn);

    VBox box = new VBox(12, row, btns);
    return wrapCard("Effects & Animation", box);
  }

  // ---------------------------------------------------------------------------------------------
  // Section: JIT metrics
  // ---------------------------------------------------------------------------------------------

  private TwCard buildMetricsCard() {
    metricsLabel = new Label(collectMetricsText());
    TwStyle.apply(metricsLabel, "font-mono", "text-sm", "text-gray-700", "dark:text-gray-300");

    TwButton batchBtn = TwButton.outline("Apply 50 styles (TwBatch)");
    batchBtn.setOnAction(
        e -> {
          // Batched style application: coalesces invalidations for better performance.
          TwBatch.run(
              () -> {
                for (int i = 0; i < 50; i++) {
                  TwStyle.apply(
                      metricsLabel, "text-sm", "font-mono", "text-gray-700", "dark:text-gray-300");
                }
              });
          refreshMetricsCard();
        });

    TwButton reportBtn = TwButton.ghost("Print metrics report");
    reportBtn.setOnAction(
        e -> {
          TailwindFXMetrics.instance().report();
          refreshMetricsCard();
        });

    VBox box = new VBox(10, metricsLabel, batchBtn, reportBtn);
    metricsCard = wrapCard("JIT Metrics", box);
    return metricsCard;
  }

  /** Refreshes the metrics card label with current counters. */
  private void refreshMetricsCard() {
    if (metricsLabel != null) {
      metricsLabel.setText(collectMetricsText());
    }
  }

  private String collectMetricsText() {
    TailwindFXMetrics m = TailwindFXMetrics.instance();
    return String.format(
        "compilations=%d · cache hits=%d · misses=%d%napply calls=%d · avg compile=%dns · uptime=%dms",
        m.compilations(), m.cacheHits(), m.cacheMisses(), m.applyCalls(), m.avgCompileNs(),
        m.uptimeMs());
  }

  // ---------------------------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------------------------

  /** Wraps gallery content into the shared card shell. */
  private TwCard wrapCard(String title, javafx.scene.Node body) {
    return card(title, null, body);
  }

  public static void main(String[] args) {
    launch(args);
  }
}
