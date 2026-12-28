package io.github.yasmramos.tailwindfx.benchmark;

import io.github.yasmramos.tailwindfx.TwStyle;
import io.github.yasmramos.tailwindfx.core.JitCompiler;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import javafx.scene.layout.Region;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * Compares warm-cache utility application with setting the equivalent prebuilt inline CSS.
 * Each worker owns an unattached region so no JavaFX event dispatch is needed.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(3)
public class StyleApplyBenchmark {

  private final Region node = new Region();
  private final String[] tokens100 = new String[100];
  private String[] tokens10;
  private String[] tokens50;
  private String cssSimple;
  private String css10;
  private String css50;
  private String css100;

  /** Warms the compiler cache and captures the final CSS after repeated properties are merged. */
  @Setup(Level.Trial)
  public void prepareStyles() {
    for (int i = 0; i < 10; i++) {
      int offset = i * 10;
      tokens100[offset] = "w-[" + (320 + i) + "px]";
      tokens100[offset + 1] = "h-[" + (180 + i) + "px]";
      tokens100[offset + 2] = "min-w-[" + (160 + i) + "px]";
      tokens100[offset + 3] = "min-h-[" + (90 + i) + "px]";
      tokens100[offset + 4] = "max-w-[" + (640 + i) + "px]";
      tokens100[offset + 5] = "max-h-[" + (360 + i) + "px]";
      tokens100[offset + 6] = "p-[" + (13 + i) + "px]";
      tokens100[offset + 7] = "rounded-[" + (4 + i) + "px]";
      tokens100[offset + 8] = "bg-[#1d4ed" + i + "]";
      tokens100[offset + 9] = "border-[#1e40a" + i + "]";
    }
    for (String token : tokens100) {
      if (!JitCompiler.compile(token).hasInlineStyle()) {
        throw new IllegalStateException("Expected inline CSS for " + token);
      }
    }
    tokens10 = Arrays.copyOf(tokens100, 10);
    tokens50 = Arrays.copyOf(tokens100, 50);
    cssSimple = inlineCss(tokens100[0]);
    css10 = inlineCss(tokens10);
    css50 = inlineCss(tokens50);
    css100 = inlineCss(tokens100);
  }

  private String inlineCss(String... tokens) {
    resetNode();
    TwStyle.apply(node, tokens);
    if (node.getStyle().isBlank() || !node.getStyleClass().isEmpty()) {
      throw new IllegalStateException("Expected only inline CSS for " + tokens.length + " tokens");
    }
    return node.getStyle();
  }

  /** Starts each iteration with an unstyled region. */
  @Setup(Level.Iteration)
  public void resetNode() {
    node.getStyleClass().clear();
    node.setStyle("");
  }

  /** Applies one arbitrary width. */
  @Benchmark
  public Region simple() {
    TwStyle.apply(node, "w-[320px]");
    return node;
  }

  /** Applies ten utilities in one call. */
  @Benchmark
  public Region batch10() {
    TwStyle.apply(node, tokens10);
    return node;
  }

  /** Applies fifty utilities in one call. */
  @Benchmark
  public Region batch50() {
    TwStyle.apply(node, tokens50);
    return node;
  }

  /** Applies one hundred utilities in one call. */
  @Benchmark
  public Region batch100() {
    TwStyle.apply(node, tokens100);
    return node;
  }

  /** Sets the CSS produced by {@link #simple()}. */
  @Benchmark
  public Region manualCssSimple() {
    node.setStyle(cssSimple);
    return node;
  }

  /** Sets the CSS produced by {@link #batch10()}. */
  @Benchmark
  public Region manualCssBatch10() {
    node.setStyle(css10);
    return node;
  }

  /** Sets the CSS produced by {@link #batch50()}. */
  @Benchmark
  public Region manualCssBatch50() {
    node.setStyle(css50);
    return node;
  }

  /** Sets the CSS produced by {@link #batch100()}. */
  @Benchmark
  public Region manualCssBatch100() {
    node.setStyle(css100);
    return node;
  }
}
