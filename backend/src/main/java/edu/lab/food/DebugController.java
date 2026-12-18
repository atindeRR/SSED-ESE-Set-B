package edu.lab.food;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Env-gated verification endpoints for Q2 latency alerting and 5xx metric validation.
 * Disabled by default; enabled only when ENABLE_ALERT_TEST=true.
 */
@RestController
@RequestMapping("/api/debug")
public class DebugController {

  @Value("${app.alert-test.enabled:false}")
  private boolean alertTestEnabled;

  @GetMapping("/slow")
  public ResponseEntity<Map<String, Object>> slow(
      @RequestParam(name = "ms", defaultValue = "1800") int ms) {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Not found"));
    }
    int clamped = Math.max(100, Math.min(5000, ms));
    try {
      Thread.sleep(clamped);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    return ResponseEntity.ok(Map.of("status", "ok", "delayedMs", clamped));
  }

  @GetMapping("/simulate-error")
  public ResponseEntity<Map<String, Object>> simulateError() {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Not found"));
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Simulated HTTP 500 error for monitoring verification"));
  }
}
