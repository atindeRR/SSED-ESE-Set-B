package edu.lab.food;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbc;
  private final AtomicBoolean schemaInitialized = new AtomicBoolean(false);

  public MenuController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  private void ensureSchema() {
    if (schemaInitialized.get()) {
      return;
    }
    synchronized (schemaInitialized) {
      if (schemaInitialized.get()) {
        return;
      }
      jdbc.execute(
          "CREATE TABLE IF NOT EXISTS menu_items ("
              + "id INT PRIMARY KEY, "
              + "name VARCHAR(120) NOT NULL, "
              + "price INT NOT NULL)");
      jdbc.execute(
          "CREATE TABLE IF NOT EXISTS orders ("
              + "order_id VARCHAR(64) PRIMARY KEY, "
              + "items_json TEXT NOT NULL, "
              + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
      Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
      if (count != null && count == 0) {
        jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (1, 'Margherita Pizza', 249)");
        jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (2, 'Veg Burger', 129)");
        jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (3, 'Pasta Alfredo', 199)");
      }
      schemaInitialized.set(true);
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    ensureSchema();
    return jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureSchema();
    return jdbc.queryForList(
        "SELECT order_id AS orderId, items_json AS items, created_at AS createdAt "
            + "FROM orders ORDER BY created_at DESC LIMIT 50");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    ensureSchema();
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    jdbc.update(
        "INSERT INTO orders (order_id, items_json, created_at) VALUES (?, ?, ?)",
        orderId,
        String.valueOf(items),
        new Timestamp(System.currentTimeMillis()));
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
      return ResponseEntity.ok(Map.of("status", "ok", "database", one != null && one == 1 ? "up" : "unknown"));
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "unavailable", "error", ex.getMessage()));
    }
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbc;

  HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
      return ResponseEntity.ok(Map.of("status", "ok", "database", one != null && one == 1 ? "up" : "unknown"));
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "unavailable", "error", ex.getMessage()));
    }
  }
}
