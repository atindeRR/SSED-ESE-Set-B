package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * REST API for the Online Food Ordering System backed by MySQL via JdbcTemplate,
 * plus controlled verification helpers gated behind app.alert-test.enabled.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private static final Logger log = LoggerFactory.getLogger(MenuController.class);
  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;
  private volatile boolean schemaInitialized = false;

  @Value("${app.alert-test.enabled:false}")
  private boolean alertTestEnabled;

  public MenuController(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void onReady() {
    ensureInitialized();
  }

  private synchronized void ensureInitialized() {
    if (schemaInitialized) {
      return;
    }
    for (int attempt = 1; attempt <= 5; attempt++) {
      try {
        jdbc.execute(
            "CREATE TABLE IF NOT EXISTS menu_items ("
                + "id INT PRIMARY KEY, "
                + "name VARCHAR(120) NOT NULL, "
                + "description VARCHAR(255) NOT NULL, "
                + "price INT NOT NULL)");

        jdbc.execute(
            "CREATE TABLE IF NOT EXISTS food_orders ("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                + "order_id VARCHAR(64) NOT NULL UNIQUE, "
                + "items_json TEXT NOT NULL, "
                + "total_amount INT NOT NULL, "
                + "status VARCHAR(32) NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
        if (count != null && count == 0) {
          seedMenu();
        }
        schemaInitialized = true;
        log.info("MySQL schema initialized and menu seeded.");
        return;
      } catch (Exception ex) {
        log.warn("Database init attempt {} failed: {}", attempt, ex.getMessage());
        try {
          Thread.sleep(2000);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return;
        }
      }
    }
  }

  private void seedMenu() {
    List<Object[]> items = List.of(
        new Object[]{1, "Margherita Pizza", "Classic wood-fired crust with mozzarella and basil", 249},
        new Object[]{2, "Veg Burger", "Crispy herb patty with cheddar, lettuce, and house sauce", 129},
        new Object[]{3, "Pasta Alfredo", "Penne tossed in creamy parmesan garlic sauce", 199},
        new Object[]{4, "Paneer Tikka Wrap", "Char-grilled paneer, mint chutney, and pickled onions", 169},
        new Object[]{5, "Cold Coffee", "Chilled espresso blended with cream and cocoa", 99}
    );
    jdbc.batchUpdate(
        "INSERT IGNORE INTO menu_items (id, name, description, price) VALUES (?, ?, ?, ?)",
        items);
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    ensureInitialized();
    return jdbc.query(
        "SELECT id, name, description, price FROM menu_items ORDER BY id ASC",
        (rs, rowNum) -> {
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("id", rs.getInt("id"));
          row.put("name", rs.getString("name"));
          row.put("description", rs.getString("description"));
          row.put("price", rs.getInt("price"));
          return row;
        });
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureInitialized();
    return jdbc.query(
        "SELECT order_id, items_json, total_amount, status, created_at FROM food_orders ORDER BY id DESC LIMIT 50",
        (rs, rowNum) -> {
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("orderId", rs.getString("order_id"));
          row.put("total", rs.getInt("total_amount"));
          row.put("status", rs.getString("status"));
          Timestamp ts = rs.getTimestamp("created_at");
          row.put("createdAt", ts != null ? ts.toInstant().toString() : Instant.now().toString());
          try {
            List<Map<String, Object>> parsed = objectMapper.readValue(
                rs.getString("items_json"), new TypeReference<>() {});
            row.put("items", parsed);
          } catch (Exception e) {
            row.put("items", List.of());
          }
          return row;
        });
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody(required = false) Map<String, Object> body) {
    ensureInitialized();
    List<?> rawItems = body != null && body.get("items") instanceof List<?> list ? list : List.of();
    int total = 0;
    for (Object obj : rawItems) {
      if (obj instanceof Map<?, ?> item && item.get("price") instanceof Number n) {
        int qty = item.get("qty") instanceof Number q ? Math.max(1, q.intValue()) : 1;
        total += n.intValue() * qty;
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis() + "-" + (100 + new Random().nextInt(900));
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(rawItems);
    } catch (Exception e) {
      itemsJson = "[]";
    }

    jdbc.update(
        "INSERT INTO food_orders (order_id, items_json, total_amount, status) VALUES (?, ?, ?, ?)",
        orderId, itemsJson, total, "CONFIRMED");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("total", total);
    response.put("status", "CONFIRMED");
    response.put("items", rawItems);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  /**
   * Exam-only controlled latency helper for Q2 Part C alert demonstration.
   * Active only when ENABLE_ALERT_TEST=true (app.alert-test.enabled=true).
   */
  @GetMapping("/debug/slow")
  public ResponseEntity<Map<String, Object>> simulateSlow(
      @RequestParam(name = "ms", defaultValue = "1800") int ms) {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoint is disabled"));
    }
    int clamped = Math.max(100, Math.min(ms, 5000));
    try {
      Thread.sleep(clamped);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
    return ResponseEntity.ok(Map.of("status", "delayed", "delayMs", clamped));
  }

  /**
   * Exam-only controlled 5xx generator for Q2 Query 3 and Panel 3 verification.
   * Active only when ENABLE_ALERT_TEST=true (app.alert-test.enabled=true).
   */
  @GetMapping("/debug/simulate-error")
  public ResponseEntity<Map<String, Object>> simulateError() {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoint is disabled"));
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Simulated 500 error for monitoring verification"));
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
