package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API controller for menu retrieval, demo order persistence, health checks,
 * and env-gated monitoring verification helpers.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final AtomicLong ORDER_SEQ = new AtomicLong(0);
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final boolean alertTestEnabled;

  public MenuController(
      JdbcTemplate jdbcTemplate,
      ObjectMapper objectMapper,
      @Value("${app.alert-test.enabled:false}") boolean alertTestEnabled) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
    this.alertTestEnabled = alertTestEnabled;
  }

  /**
   * Returns all menu items persisted in MySQL.
   */
  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  /**
   * Persists a demo order in MySQL and returns the confirmation payload.
   */
  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body)
      throws JsonProcessingException {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis() + "-" + ORDER_SEQ.incrementAndGet();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  /**
   * Returns the most recent persisted demo orders for verification.
   */
  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    return jdbcTemplate.queryForList(
        "SELECT id, order_id, items_json, created_at FROM orders ORDER BY id DESC LIMIT 50");
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  /**
   * Exam-only controlled latency endpoint (active only when ENABLE_ALERT_TEST=true).
   */
  @GetMapping("/debug/slow")
  public ResponseEntity<Map<String, Object>> simulateSlow(
      @RequestParam(name = "ms", required = false, defaultValue = "1800") long ms)
      throws InterruptedException {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoint is disabled"));
    }
    long clampedMs = Math.max(100L, Math.min(ms, 5000L));
    Thread.sleep(clampedMs);
    return ResponseEntity.ok(Map.of("status", "delayed", "delayMs", clampedMs));
  }

  /**
   * Exam-only controlled HTTP 500 endpoint (active only when ENABLE_ALERT_TEST=true).
   */
  @GetMapping("/debug/simulate-error")
  public ResponseEntity<Map<String, Object>> simulateError() {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoint is disabled"));
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Simulated HTTP 500 error for monitoring verification", "status", 500));
  }
}

/**
 * Lightweight root health endpoint used by Kubernetes liveness and readiness probes.
 */
@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
