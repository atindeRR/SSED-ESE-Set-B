package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.sql.Timestamp;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final Logger log = LoggerFactory.getLogger(MenuController.class);

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void initSchemaAndSeedMenu() {
    int maxAttempts = 12;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS menu_items (
              id INT AUTO_INCREMENT PRIMARY KEY,
              name VARCHAR(120) NOT NULL UNIQUE,
              description VARCHAR(255) NOT NULL,
              price INT NOT NULL
            )
            """);

        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS orders (
              id BIGINT AUTO_INCREMENT PRIMARY KEY,
              order_code VARCHAR(64) NOT NULL UNIQUE,
              items_json TEXT NOT NULL,
              total_amount INT NOT NULL,
              status VARCHAR(32) NOT NULL DEFAULT 'CONFIRMED',
              created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """);

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
        if (count == null || count == 0) {
          jdbcTemplate.update(
              "INSERT IGNORE INTO menu_items (name, description, price) VALUES (?, ?, ?)",
              "Margherita Pizza", "Classic wood-fired tomato, basil & mozzarella", 249);
          jdbcTemplate.update(
              "INSERT IGNORE INTO menu_items (name, description, price) VALUES (?, ?, ?)",
              "Veg Burger", "Crispy herb patty with cheddar & house sauce", 129);
          jdbcTemplate.update(
              "INSERT IGNORE INTO menu_items (name, description, price) VALUES (?, ?, ?)",
              "Pasta Alfredo", "Penne tossed in creamy garlic parmesan sauce", 199);
          jdbcTemplate.update(
              "INSERT IGNORE INTO menu_items (name, description, price) VALUES (?, ?, ?)",
              "Paneer Tikka Wrap", "Char-grilled spiced paneer in warm tortilla", 179);
          jdbcTemplate.update(
              "INSERT IGNORE INTO menu_items (name, description, price) VALUES (?, ?, ?)",
              "Cold Coffee", "Chilled espresso blend with whipped cream", 99);
          log.info("Seeded initial menu_items rows in MySQL");
        }
        return;
      } catch (Exception ex) {
        log.warn("MySQL init attempt {}/{} failed: {}", attempt, maxAttempts, ex.getMessage());
        if (attempt == maxAttempts) {
          throw ex;
        }
        try {
          Thread.sleep(3000L);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new IllegalStateException("Interrupted while waiting for MySQL", ie);
        }
      }
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbcTemplate.queryForList(
        "SELECT id, name, description, price FROM menu_items ORDER BY id ASC");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
        "SELECT id, order_code, items_json, total_amount, status, created_at FROM orders ORDER BY id DESC LIMIT 25");
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> order = new LinkedHashMap<>();
      order.put("id", row.get("id"));
      order.put("orderId", row.get("order_code"));
      order.put("totalAmount", row.get("total_amount"));
      order.put("status", row.get("status"));
      Object ts = row.get("created_at");
      order.put("createdAt", ts instanceof Timestamp ? ts.toString() : String.valueOf(ts));
      try {
        List<Map<String, Object>> items = objectMapper.readValue(
            String.valueOf(row.get("items_json")), new TypeReference<>() {});
        order.put("items", items);
      } catch (Exception e) {
        order.put("items", List.of());
      }
      result.add(order);
    }
    return result;
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody(required = false) Map<String, Object> body) {
    Object rawItems = body == null ? null : body.get("items");
    if (!(rawItems instanceof List<?> itemsList) || itemsList.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of(
          "error", "Order must contain at least one item"));
    }

    int totalAmount = 0;
    for (Object itemObj : itemsList) {
      if (itemObj instanceof Map<?, ?> itemMap && itemMap.get("price") instanceof Number priceNum) {
        int qty = 1;
        if (itemMap.get("quantity") instanceof Number qtyNum) {
          qty = Math.max(1, qtyNum.intValue());
        }
        totalAmount += priceNum.intValue() * qty;
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(itemsList);
    } catch (JsonProcessingException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("error", "Invalid items payload"));
    }

    jdbcTemplate.update(
        "INSERT INTO orders (order_code, items_json, total_amount, status) VALUES (?, ?, ?, ?)",
        orderId, itemsJson, totalAmount, "CONFIRMED");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("totalAmount", totalAmount);
    response.put("status", "CONFIRMED");
    response.put("items", itemsList);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}

@RestController
@RequestMapping("/api/debug")
class DebugController {
  private final boolean alertTestEnabled;

  DebugController(@Value("${app.alert-test.enabled:false}") boolean alertTestEnabled) {
    this.alertTestEnabled = alertTestEnabled;
  }

  @GetMapping("/slow")
  public ResponseEntity<Map<String, Object>> slow(
      @RequestParam(name = "ms", defaultValue = "1800") long ms) {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoints are disabled"));
    }
    long clampedMs = Math.max(100L, Math.min(5000L, ms));
    try {
      Thread.sleep(clampedMs);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "interrupted"));
    }
    return ResponseEntity.ok(Map.of("status", "ok", "sleptMs", clampedMs));
  }

  @GetMapping("/simulate-error")
  public ResponseEntity<Map<String, Object>> simulateError() {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Alert test endpoints are disabled"));
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of(
            "status", "error",
            "message", "Simulated HTTP 500 response for Prometheus/Grafana verification"));
  }
}
