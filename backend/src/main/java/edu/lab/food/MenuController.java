package edu.lab.food;

import java.util.*;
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

  private synchronized void ensureSchema() {
    if (schemaInitialized.get()) {
      return;
    }
    jdbc.execute("""
        CREATE TABLE IF NOT EXISTS menu_items (
          id INT AUTO_INCREMENT PRIMARY KEY,
          name VARCHAR(120) NOT NULL,
          price INT NOT NULL
        )
        """);
    jdbc.execute("""
        CREATE TABLE IF NOT EXISTS orders (
          id INT AUTO_INCREMENT PRIMARY KEY,
          order_id VARCHAR(64) NOT NULL,
          items_json TEXT NOT NULL,
          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
        """);
    Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbc.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Margherita Pizza", 249);
      jdbc.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Veg Burger", 129);
      jdbc.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Pasta Alfredo", 199);
    }
    schemaInitialized.set(true);
  }

  @GetMapping("/menu")
  public ResponseEntity<?> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs,
      @RequestParam(name = "simulateError", required = false, defaultValue = "false") boolean simulateError)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    if (simulateError) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated internal server error"));
    }
    ensureSchema();
    List<Map<String, Object>> items = jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
    return ResponseEntity.ok(items);
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(
      @RequestBody Map<String, Object> body,
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    ensureSchema();
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, String.valueOf(items));
    return ResponseEntity.ok(Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items));
  }

  @GetMapping("/orders")
  public ResponseEntity<List<Map<String, Object>>> listOrders() {
    ensureSchema();
    return ResponseEntity.ok(jdbc.queryForList("SELECT id, order_id, items_json, created_at FROM orders ORDER BY id DESC LIMIT 20"));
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
