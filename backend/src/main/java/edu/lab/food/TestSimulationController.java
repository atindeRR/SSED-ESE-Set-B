package edu.lab.food;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlled testing endpoints for demonstrating Q2 HTTP 5xx metrics and P95 latency alerting.
 * Only registered when both a non-production profile ("dev" or "testing") is active
 * and {@code app.testing.enabled=true}. Disabled by default.
 */
@RestController
@RequestMapping("/api/test")
@Profile({"dev", "testing"})
@ConditionalOnProperty(name = "app.testing.enabled", havingValue = "true", matchIfMissing = false)
public class TestSimulationController {

  private static final long MAX_DELAY_MS = 15000L;

  /** Simulates slow responses (default 1500ms) to trigger P95 latency > 1s alerts. */
  @GetMapping("/slow")
  public ResponseEntity<Map<String, Object>> slow(
      @RequestParam(defaultValue = "1500") long delayMs) throws InterruptedException {
    long boundedDelay = Math.max(0L, Math.min(delayMs, MAX_DELAY_MS));
    Thread.sleep(boundedDelay);
    return ResponseEntity.ok(
        Map.of(
            "status", "ok",
            "simulatedDelayMs", boundedDelay,
            "message", "Controlled latency simulation completed"));
  }

  /** Simulates an HTTP 500 error for validating PromQL 5xx rate queries. */
  @RequestMapping(
      value = "/error",
      method = {RequestMethod.GET, RequestMethod.POST})
  public ResponseEntity<Map<String, Object>> error() {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(
            Map.of(
                "status", 500,
                "error", "Internal Server Error",
                "message", "Controlled 5xx simulation triggered"));
  }
}
