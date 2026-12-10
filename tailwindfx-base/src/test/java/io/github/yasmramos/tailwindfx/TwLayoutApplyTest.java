package io.github.yasmramos.tailwindfx;

import static org.junit.jupiter.api.Assertions.*;

import io.github.yasmramos.tailwindfx.layout.TwFlexPane;
import io.github.yasmramos.tailwindfx.layout.TwGridPane;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

/**
 * Tests for {@link TwLayout#apply} spacing tokens.
 *
 * <p>Regression coverage for arbitrary values: {@code gap-[16px]} used to throw a
 * {@link NumberFormatException} (uncaught) and, when it did not, the value was still multiplied by
 * the spacing unit, yielding 64px instead of 16px.
 */
@DisplayName("TwLayout apply Tests")
class TwLayoutApplyTest extends ApplicationTest {

  @Override
  public void start(javafx.stage.Stage stage) {
    Pane root = new Pane();
    stage.setScene(new Scene(root, 400, 300));
    stage.show();
  }

  private HBox containerWithGap(String token) {
    HBox box = new HBox();
    interact(() -> TwLayout.apply(box, token));
    return box;
  }

  @Test
  @DisplayName("gap-4 applies the scale value (4 x unit = 16px)")
  void testScaleGap() {
    assertEquals(16.0, containerWithGap("gap-4").getSpacing());
  }

  @Test
  @DisplayName("gap-[16px] applies 16px, not 16 x unit")
  void testArbitraryPxGap() {
    assertEquals(16.0, containerWithGap("gap-[16px]").getSpacing());
  }

  @Test
  @DisplayName("gap-[1.5rem] resolves through the spacing unit (1.5 x 4 = 6px)")
  void testArbitraryRemGap() {
    assertEquals(6.0, containerWithGap("gap-[1.5rem]").getSpacing());
  }

  @Test
  @DisplayName("Non-numeric arbitrary gap is ignored instead of throwing")
  void testNonNumericArbitraryGapIsIgnored() {
    assertEquals(0.0, containerWithGap("gap-[calc(1rem+2px)]").getSpacing());
  }

  @Test
  @DisplayName("Arbitrary and non-numeric grid counts do not throw")
  void testGridCountsAreGuarded() {
    io.github.yasmramos.tailwindfx.layout.TwGridPane grid =
        io.github.yasmramos.tailwindfx.layout.TwGridPane.create().build();

    // Before the fix, a non-numeric arbitrary count ("repeat(3,1fr)") reached
    // Integer.parseInt and threw an uncaught NumberFormatException.
    interact(() -> TwLayout.apply(grid, "grid-cols-[repeat(3,1fr)]"));
    interact(() -> TwLayout.apply(grid, "grid-cols-3"));
    interact(() -> TwLayout.apply(grid, "col-span-abc"));
  }

  // ---------------------------------------------------------------------------
  // Flex/grid container and item token coverage.
  // ---------------------------------------------------------------------------

  /** Applies a single token to a fresh Pane and returns the (possibly migrated) child. */
  private Pane migrated(String token) {
    Pane parent = new Pane();
    Pane source = new Pane();
    interact(
        () -> {
          parent.getChildren().add(source);
          TwLayout.apply(source, token);
        });
    return (Pane) parent.getChildren().get(0);
  }

  @Test
  @DisplayName("flex-row / flex-col migrate to HBox / VBox")
  void testFlexDirectionTokens() {
    assertTrue(migrated("flex-row") instanceof HBox, "flex-row should migrate to HBox");
    assertTrue(migrated("flex-col") instanceof VBox, "flex-col should migrate to VBox");
  }

  @Test
  @DisplayName("reverse flex directions migrate to a TwFlexPane with the right direction")
  void testFlexReverseDirectionTokens() {
    Pane rowReverse = migrated("flex-row-reverse");
    assertTrue(rowReverse instanceof TwFlexPane, "flex-row-reverse should migrate to TwFlexPane");
    assertEquals(TwFlexPane.Direction.ROW_REVERSE, ((TwFlexPane) rowReverse).getDirection());

    Pane colReverse = migrated("flex-col-reverse");
    assertTrue(colReverse instanceof TwFlexPane, "flex-col-reverse should migrate to TwFlexPane");
    assertEquals(TwFlexPane.Direction.COL_REVERSE, ((TwFlexPane) colReverse).getDirection());
  }

  @Test
  @DisplayName("wrap, justify, items and content tokens are accepted")
  void testFlexAlignmentAndWrapTokens() {
    String[] tokens = {
      "flex-wrap",
      "flex-nowrap",
      "justify-start",
      "justify-end",
      "justify-center",
      "justify-between",
      "justify-around",
      "justify-evenly",
      "items-start",
      "items-end",
      "items-center",
      "items-baseline",
      "items-stretch",
      "content-start",
      "content-end",
      "content-center",
      "content-between",
      "content-around",
      "content-stretch"
    };
    for (String token : tokens) {
      assertDoesNotThrow(
          () -> {
            migrated(token);
          },
          token);
    }
  }

  @Test
  @DisplayName("flex item tokens set grow/shrink on a TwFlexPane child")
  void testFlexItemTokens() {
    TwFlexPane flex = new TwFlexPane();
    Node child = new javafx.scene.shape.Rectangle(10, 10);
    interact(() -> flex.getChildren().add(child));

    interact(() -> TwLayout.apply(child, "grow"));
    assertEquals(1.0, TwFlexPane.getGrow(child));

    interact(() -> TwLayout.apply(child, "flex-1"));
    assertEquals(1.0, TwFlexPane.getGrow(child));

    interact(() -> TwLayout.apply(child, "shrink"));
    assertEquals(0.0, TwFlexPane.getShrink(child));

    interact(() -> TwLayout.apply(child, "flex-none"));
    assertEquals(0.0, TwFlexPane.getShrink(child));

    interact(() -> TwLayout.apply(child, "flex-auto"));
    assertEquals(1.0, TwFlexPane.getGrow(child));
    assertEquals(1.0, TwFlexPane.getShrink(child));

    interact(() -> TwLayout.apply(child, "flex-[2]"));
    assertEquals(2.0, TwFlexPane.getGrow(child));

    // Invalid numeric flex value is ignored, leaving the previous value untouched.
    interact(() -> TwLayout.apply(child, "flex-[abc]"));
    assertEquals(2.0, TwFlexPane.getGrow(child));
  }

  @Test
  @DisplayName("flex item tokens are no-ops without a TwFlexPane parent")
  void testFlexItemWithoutFlexParent() {
    Node orphan = new javafx.scene.shape.Rectangle(10, 10);
    assertDoesNotThrow(
        () -> {
          interact(() -> TwLayout.apply(orphan, "grow"));
        });

    Pane plain = new Pane();
    Node child = new javafx.scene.shape.Rectangle(10, 10);
    interact(() -> plain.getChildren().add(child));
    assertDoesNotThrow(
        () -> {
          interact(() -> TwLayout.apply(child, "grow"));
        });
  }

  @Test
  @DisplayName("grid item tokens set spans on a TwGridPane child")
  void testGridItemTokens() {
    TwGridPane grid = TwGridPane.create().build();
    Node child = new javafx.scene.shape.Rectangle(10, 10);
    interact(() -> grid.getChildren().add(child));

    interact(() -> TwLayout.apply(child, "col-span-2"));
    assertEquals(2, TwGridPane.getColSpan(child));

    interact(() -> TwLayout.apply(child, "row-span-3"));
    assertEquals(3, TwGridPane.getRowSpan(child));

    // Invalid span is ignored; unimplemented start/end tokens are no-ops.
    assertDoesNotThrow(
        () -> {
          interact(() -> TwLayout.apply(child, "col-span-abc"));
          interact(() -> TwLayout.apply(child, "col-start-1"));
          interact(() -> TwLayout.apply(child, "row-end-2"));
        });
  }

  @Test
  @DisplayName("grid item tokens are no-ops without a TwGridPane parent")
  void testGridItemWithoutGridParent() {
    Pane plain = new Pane();
    Node child = new javafx.scene.shape.Rectangle(10, 10);
    interact(() -> plain.getChildren().add(child));
    assertDoesNotThrow(
        () -> {
          interact(() -> TwLayout.apply(child, "col-span-2"));
        });
  }

  @Test
  @DisplayName("grid container tokens are accepted")
  void testGridContainerTokens() {
    TwGridPane grid = TwGridPane.create().build();
    String[] tokens = {
      "grid-cols-3",
      "grid-rows-2",
      "grid-flow-row",
      "grid-flow-col",
      "grid-flow-dense",
      "grid-flow-row-dense",
      "grid-flow-col-dense"
    };
    for (String token : tokens) {
      assertDoesNotThrow(
          () -> {
            interact(() -> TwLayout.apply(grid, token));
          },
          token);
    }
  }

  @Test
  @DisplayName("gap axis tokens are accepted")
  void testGapAxisTokens() {
    assertDoesNotThrow(
        () -> {
          migrated("gap-x-4");
          migrated("gap-y-4");
        });
  }
}
