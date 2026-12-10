package io.github.yasmramos.tailwindfx.metrics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Unit tests for TailwindFXMetrics. */
@DisplayName("TailwindFXMetrics Tests")
class TailwindFXMetricsTest {

  private TailwindFXMetrics metrics;

  @BeforeEach
  void setUp() {
    metrics = TailwindFXMetrics.instance();
    metrics.reset();
    metrics.setEnabled(true);
  }

  @Nested
  @DisplayName("Counters")
  class CounterTests {

    @Test
    @DisplayName("Should record cache hit")
    void testRecordCacheHit() {
      long before = metrics.cacheHits();
      metrics.recordCacheHit();
      long after = metrics.cacheHits();

      assertEquals(before + 1, after);
    }

    @Test
    @DisplayName("Should record cache miss")
    void testRecordCacheMiss() {
      long before = metrics.cacheMisses();
      metrics.recordCacheMiss();
      long after = metrics.cacheMisses();

      assertEquals(before + 1, after);
    }

    @Test
    @DisplayName("Should record compilation time")
    void testRecordCompilation() {
      metrics.recordCompilation(1000);

      assertTrue(metrics.compilations() > 0);
    }
  }

  @Nested
  @DisplayName("Cache Hit Ratio")
  class CacheHitRatioTests {

    @Test
    @DisplayName("Should calculate hit ratio correctly")
    void testHitRatio() {
      metrics.recordCacheHit();
      metrics.recordCacheHit();
      metrics.recordCacheMiss();

      double ratio = metrics.cacheHitRatio();
      assertEquals(0.666, ratio, 0.01);
    }

    @Test
    @DisplayName("Should return 1.0 when no misses")
    void testAllHits() {
      metrics.recordCacheHit();
      metrics.recordCacheHit();

      assertEquals(1.0, metrics.cacheHitRatio());
    }

    @Test
    @DisplayName("Should return 0.0 when no hits")
    void testAllMisses() {
      metrics.recordCacheMiss();
      metrics.recordCacheMiss();

      assertEquals(0.0, metrics.cacheHitRatio());
    }

    @Test
    @DisplayName("Should handle zero total operations")
    void testZeroOperations() {
      assertEquals(1.0, metrics.cacheHitRatio());
    }
  }

  @Nested
  @DisplayName("Average Compile Time")
  class CompileTimeTests {

    @Test
    @DisplayName("Should calculate average compile time")
    void testAverageCompileTime() {
      metrics.recordCompilation(100);
      metrics.recordCompilation(200);
      metrics.recordCompilation(300);

      long avg = metrics.avgCompileNs();
      assertEquals(200.0, avg, 50.0);
    }

    @Test
    @DisplayName("Should handle zero compilations")
    void testZeroCompilations() {
      assertEquals(0, metrics.avgCompileNs());
    }
  }

  @Nested
  @DisplayName("Alerts")
  class AlertTests {

    @Test
    @DisplayName("Should trigger alert on low cache hit ratio")
    void testLowCacheHitRatioAlert() {
      metrics.setEnabled(true);
      metrics.onAlert(
          (metric, current, threshold) -> {
            // Alert callback - just verify it doesn't throw
          });
      metrics.alertOnLowCacheHitRatio(0.01);
      metrics.recordCacheMiss();
      metrics.recordCacheMiss();
      metrics.recordCacheMiss();

      // Should not throw exception
    }

    @Test
    @DisplayName("Should enable/disable metrics")
    void testEnableDisable() {
      metrics.setEnabled(false);
      assertFalse(metrics.isEnabled());

      metrics.setEnabled(true);
      assertTrue(metrics.isEnabled());
    }

    @Test
    @DisplayName("Alert sampling fires exactly once per 50 cache misses")
    void testAlertSamplingIsExactlyOncePerInterval() {
      int[] alerts = {0};
      metrics.setEnabled(true);
      // Seed hits so that hits+misses is already above the 100-lookup warm-up gate; otherwise
      // checkAlerts() would bail out before ever evaluating a threshold.
      for (int i = 0; i < 200; i++) {
        metrics.recordCacheHit();
      }
      // A ratio of 1.0 can never be met with any miss recorded, so every evaluation alerts.
      metrics.alertOnLowCacheHitRatio(1.0);
      metrics.onAlert((metric, current, threshold) -> alerts[0]++);

      // 200 misses == 4 sampling intervals, so exactly 4 threshold evaluations must be delivered.
      for (int i = 0; i < 200; i++) {
        metrics.recordCacheMiss();
      }

      assertEquals(
          4,
          alerts[0],
          "alerts must fire once per completed 50-miss interval, not once per miss");
    }

    @Test
    @DisplayName("A partial sampling interval fires no alert")
    void testNoAlertForPartialInterval() {
      int[] alerts = {0};
      metrics.setEnabled(true);
      for (int i = 0; i < 200; i++) {
        metrics.recordCacheHit();
      }
      metrics.alertOnLowCacheHitRatio(1.0);
      metrics.onAlert((metric, current, threshold) -> alerts[0]++);

      for (int i = 0; i < 49; i++) {
        metrics.recordCacheMiss();
      }

      assertEquals(0, alerts[0], "49 misses must not complete a 50-miss interval");
    }

    @Test
    @DisplayName("Concurrent misses sample every interval exactly once")
    void testAlertSamplingIsNotLostUnderConcurrency() throws InterruptedException {
      // The regression this guards: recordCacheMiss() used to re-read the counter with get()
      // instead of using the value returned by its own incrementAndGet(). Under concurrency the
      // re-read observes another thread's increment, so whole 50-miss intervals could be skipped
      // and the alert count came out below the expected value.
      int[] alerts = {0};
      metrics.setEnabled(true);
      for (int i = 0; i < 200; i++) {
        metrics.recordCacheHit();
      }
      metrics.alertOnLowCacheHitRatio(1.0);
      metrics.onAlert((metric, current, threshold) -> alerts[0]++);

      Thread[] threads = new Thread[8];
      for (int t = 0; t < threads.length; t++) {
        threads[t] =
            new Thread(
                () -> {
                  for (int i = 0; i < 50; i++) {
                    metrics.recordCacheMiss();
                  }
                });
      }
      for (Thread thread : threads) {
        thread.start();
      }
      for (Thread thread : threads) {
        thread.join();
      }

      assertEquals(400, metrics.cacheMisses(), "all misses must be counted");
      assertEquals(
          8,
          alerts[0],
          "400 concurrent misses must yield exactly 8 sampling intervals, none lost or duplicated");
    }

    @Test
    @DisplayName("Disabled metrics are reported distinctly from 'no data collected'")
    void testHealthIssuesDistinguishDisabledFromEmpty() {
      // Enabled but nothing recorded -> "no data" issue, not "disabled".
      metrics.setEnabled(true);
      metrics.reset();
      List<String> enabledIssues =
          metrics.checkHealth().stream().map(TailwindFXMetrics.HealthIssue::message).toList();
      assertTrue(
          enabledIssues.stream().anyMatch(m -> m.contains("No metrics data collected")),
          "an enabled collector with no activity must report missing data: " + enabledIssues);
      assertFalse(
          enabledIssues.stream().anyMatch(m -> m.contains("disabled")),
          "an enabled collector must not be reported as disabled: " + enabledIssues);

      // Disabled -> its own dedicated issue.
      metrics.setEnabled(false);
      List<String> disabledIssues =
          metrics.checkHealth().stream().map(TailwindFXMetrics.HealthIssue::message).toList();
      assertTrue(
          disabledIssues.stream().anyMatch(m -> m.contains("disabled")),
          "a disabled collector must report that metrics are off: " + disabledIssues);
      assertFalse(
          disabledIssues.stream().anyMatch(m -> m.contains("No metrics data collected")),
          "a disabled collector must not be reported as silently missing data: " + disabledIssues);

      // Restore for the remaining tests in this class.
      metrics.setEnabled(true);
    }
  }

  @Nested
  @DisplayName("Reset")
  class ResetTests {

    @Test
    @DisplayName("Should reset all counters")
    void testReset() {
      metrics.recordCacheHit();
      metrics.recordCacheMiss();
      metrics.recordCompilation(100);

      metrics.reset();

      assertEquals(0, metrics.cacheHits());
      assertEquals(0, metrics.cacheMisses());
      assertEquals(0, metrics.compilations());
    }
  }

  @Nested
  @DisplayName("Report")
  class ReportTests {

    @Test
    @DisplayName("Should generate report without errors")
    void testReportGeneration() {
      metrics.recordCacheHit();
      metrics.recordCacheMiss();
      metrics.recordCompilation(100);

      String report = metrics.report();

      assertNotNull(report);
      assertFalse(report.isEmpty());
    }

    @Test
    @DisplayName("Should print report without errors")
    void testPrintReport() {
      // Should not throw exception
      assertDoesNotThrow(
          () -> {
            metrics.print();
          });
    }
  }

  @Nested
  @DisplayName("Extended counters, alerts and health checks")
  class ExtendedCoverageTests {

    @org.junit.jupiter.api.AfterEach
    void clearAlertConfig() {
      metrics.onAlert(null);
      metrics.alertOnLowCacheHitRatio(0);
      metrics.alertOnHighConflictRate(0);
      metrics.alertOnSlowCompile(0);
    }

    @Test
    @DisplayName("Records untimed compilations and all simple counters")
    void testSimpleCounters() {
      metrics.recordCompilation();
      assertEquals(1, metrics.compilations());

      metrics.recordConflictResolution("w");
      metrics.recordConflictResolution("p");
      metrics.recordConflictResolution("w");
      assertEquals(3, metrics.conflictResolutions());

      metrics.recordThemeSwitch();
      metrics.recordAnimationPlay();
      assertEquals(1, metrics.themeSwitches());
      assertEquals(1, metrics.animationPlays());
    }

    @Test
    @DisplayName("Disabled collector ignores every record method")
    void testDisabledCollectorIgnoresRecords() {
      metrics.setEnabled(false);
      metrics.recordCompilation();
      metrics.recordCompilation(10);
      metrics.recordConflictResolution("w");
      metrics.recordThemeSwitch();
      metrics.recordAnimationPlay();
      metrics.recordLayoutPass(10);
      metrics.recordApply(5);

      assertEquals(0, metrics.compilations());
      assertEquals(0, metrics.conflictResolutions());
      assertEquals(0, metrics.themeSwitches());
      assertEquals(0, metrics.animationPlays());
      assertEquals(0, metrics.layoutPasses());
      assertEquals(0, metrics.applyCalls());
    }

    @Test
    @DisplayName("Average layout time is zero without passes and averaged with them")
    void testAverageLayoutTime() {
      assertEquals(0, metrics.avgLayoutNs());

      metrics.recordLayoutPass(2_000_000);
      metrics.recordLayoutPass(4_000_000);
      assertEquals(2, metrics.layoutPasses());
      assertEquals(3_000_000, metrics.avgLayoutNs());
    }

    @Test
    @DisplayName("Conflict counts are grouped by category, most frequent first")
    void testConflictsByCategory() {
      metrics.recordConflictResolution("w");
      metrics.recordConflictResolution("w");
      metrics.recordConflictResolution("p");

      var byCategory = metrics.conflictsByCategory();
      assertEquals(2L, byCategory.get("w"));
      assertEquals(1L, byCategory.get("p"));
      assertEquals("w", byCategory.keySet().iterator().next());
    }

    @Test
    @DisplayName("High conflict rate alert fires through the sampling hook")
    void testHighConflictRateAlert() {
      java.util.List<String> fired = new java.util.ArrayList<>();
      metrics.onAlert((metric, current, threshold) -> fired.add(metric));
      metrics.alertOnLowCacheHitRatio(0);
      metrics.alertOnSlowCompile(0);
      metrics.alertOnHighConflictRate(0.10);

      metrics.recordApply(10);
      metrics.recordConflictResolution("w");
      metrics.recordConflictResolution("w"); // 2/10 = 0.2 > 0.1
      for (int i = 0; i < 50; i++) {
        metrics.recordCacheMiss();
      }

      assertTrue(fired.contains("conflictRate"), "expected conflictRate alert, got " + fired);
    }

    @Test
    @DisplayName("Slow compile alert fires through the sampling hook")
    void testSlowCompileAlert() {
      java.util.List<String> fired = new java.util.ArrayList<>();
      metrics.onAlert((metric, current, threshold) -> fired.add(metric));
      metrics.alertOnLowCacheHitRatio(0);
      metrics.alertOnHighConflictRate(0);
      metrics.alertOnSlowCompile(0.5);

      metrics.recordCompilation(2_000_000); // 2 ms average
      for (int i = 0; i < 50; i++) {
        metrics.recordCacheMiss();
      }

      assertTrue(fired.contains("avgCompileMs"), "expected avgCompileMs alert, got " + fired);
    }

    @Test
    @DisplayName("Report includes top conflicts and layout averages")
    void testReportWithConflictsAndLayout() {
      metrics.recordCacheHit();
      metrics.recordCacheMiss();
      metrics.recordCompilation(1000);
      metrics.recordApply(3);
      metrics.recordConflictResolution("w");
      metrics.recordThemeSwitch();
      metrics.recordAnimationPlay();
      metrics.recordLayoutPass(1_000_000);

      String report = metrics.report();
      assertTrue(report.contains("Top conflicts"), report);
      assertTrue(report.contains("w=1"), report);
      assertTrue(report.contains("Layout passes"), report);
      assertEquals(report, metrics.toString());
    }

    @Test
    @DisplayName("Empty report renders N/A for unavailable averages")
    void testEmptyReport() {
      String report = metrics.report();
      assertTrue(report.contains("N/A"), report);
    }

    @Test
    @DisplayName("Health check flags a low cache hit ratio")
    void testHealthLowCacheRatio() {
      metrics.onAlert(null);
      for (int i = 0; i < 100; i++) {
        metrics.recordCacheMiss();
      }
      assertTrue(
          messages(metrics.checkHealth()).stream().anyMatch(m -> m.contains("Low JIT cache hit")),
          messages(metrics.checkHealth()).toString());
    }

    @Test
    @DisplayName("Health check flags a high conflict resolution rate")
    void testHealthHighConflictRate() {
      metrics.recordApply(10);
      for (int i = 0; i < 5; i++) {
        metrics.recordConflictResolution("w");
      }
      assertTrue(
          messages(metrics.checkHealth()).stream()
              .anyMatch(m -> m.contains("High conflict resolution rate")),
          messages(metrics.checkHealth()).toString());
    }

    @Test
    @DisplayName("Health check flags slow layout passes")
    void testHealthSlowLayout() {
      for (int i = 0; i < 10; i++) {
        metrics.recordLayoutPass(3_000_000);
      }
      assertTrue(
          messages(metrics.checkHealth()).stream()
              .anyMatch(m -> m.contains("Slow TwFlexPane/TwGridPane layout")),
          messages(metrics.checkHealth()).toString());
    }

    @Test
    @DisplayName("Health check flags slow JIT compilation")
    void testHealthSlowCompile() {
      for (int i = 0; i < 10; i++) {
        metrics.recordCompilation(2_000_000);
      }
      assertTrue(
          messages(metrics.checkHealth()).stream()
              .anyMatch(m -> m.contains("Slow JIT compilation")),
          messages(metrics.checkHealth()).toString());
    }

    @Test
    @DisplayName("Healthy metrics report no issues and printHealth succeeds")
    void testHealthyMetrics() {
      metrics.recordCacheHit();
      assertTrue(metrics.checkHealth().isEmpty(), messages(metrics.checkHealth()).toString());
      assertDoesNotThrow(metrics::printHealth);
    }

    @Test
    @DisplayName("printHealth renders issues when the collector is disabled")
    void testPrintHealthWithIssues() {
      metrics.setEnabled(false);
      assertDoesNotThrow(metrics::printHealth);
    }

    private static java.util.List<String> messages(
        java.util.List<TailwindFXMetrics.HealthIssue> issues) {
      return issues.stream().map(TailwindFXMetrics.HealthIssue::message).toList();
    }
  }
}
