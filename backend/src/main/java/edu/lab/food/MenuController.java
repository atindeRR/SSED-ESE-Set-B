package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private volatile boolean tableReady = false;

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    this.objectMapper = objectMapper;
  }

  private void ensureOrdersTable() {
    if (jdbcTemplate != null && !tableReady) {
      synchronized (this) {
        if (!tableReady) {
          jdbcTemplate.execute(
              "CREATE TABLE IF NOT EXISTS demo_orders ("
                  + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                  + "order_id VARCHAR(64) NOT NULL, "
                  + "items_json TEXT NOT NULL, "
                  + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
          tableReady = true;
        }
      }
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(name = "delayMs", required = false) Long delayMs)
      throws InterruptedException {
    if (delayMs != null && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000L));
    }
    return menu;
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody Map<String, Object> body) {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    boolean persisted = false;

    if (jdbcTemplate != null) {
      try {
        ensureOrdersTable();
        String itemsJson = objectMapper.writeValueAsString(items);
        jdbcTemplate.update(
            "INSERT INTO demo_orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
        persisted = true;
      } catch (Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(Map.of("message", "Failed to persist order", "error", ex.getMessage()));
      }
    }

    return ResponseEntity.ok(Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "persisted", persisted,
        "items", items));
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    if (jdbcTemplate == null) {
      return List.of();
    }
    ensureOrdersTable();
    return jdbcTemplate.queryForList(
        "SELECT id, order_id, items_json, created_at FROM demo_orders ORDER BY id DESC LIMIT 50");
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
