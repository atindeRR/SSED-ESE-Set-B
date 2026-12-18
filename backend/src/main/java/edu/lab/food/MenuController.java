package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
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
  private final ObjectMapper objectMapper;
  private final AtomicBoolean schemaReady = new AtomicBoolean(false);

  private final List<Map<String, Object>> fallbackMenu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  private synchronized void ensureSchema() {
    if (schemaReady.get()) {
      return;
    }
    jdbc.execute("""
      CREATE TABLE IF NOT EXISTS menu_items (
        id INT PRIMARY KEY,
        name VARCHAR(120) NOT NULL,
        price INT NOT NULL
      )
      """);
    jdbc.execute("""
      CREATE TABLE IF NOT EXISTS orders (
        id BIGINT AUTO_INCREMENT PRIMARY KEY,
        order_id VARCHAR(64) NOT NULL UNIQUE,
        items_json TEXT NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
      )
      """);
    Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 1, "Margherita Pizza", 249);
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 2, "Veg Burger", 129);
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 3, "Pasta Alfredo", 199);
    }
    schemaReady.set(true);
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(name = "delayMs", defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    try {
      ensureSchema();
      return jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
    } catch (Exception ex) {
      return fallbackMenu;
    }
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    boolean persisted = false;
    try {
      ensureSchema();
      String itemsJson = objectMapper.writeValueAsString(items);
      jdbc.update(
          "INSERT INTO orders (order_id, items_json, created_at) VALUES (?, ?, ?)",
          orderId,
          itemsJson,
          Timestamp.from(Instant.now()));
      persisted = true;
    } catch (Exception ignored) {
      // Fallback gracefully if database is temporarily unreachable
    }
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("items", items);
    response.put("persisted", persisted);
    return response;
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    try {
      ensureSchema();
      return jdbc.queryForList(
          "SELECT order_id AS orderId, items_json AS itemsJson, created_at AS createdAt "
              + "FROM orders ORDER BY id DESC LIMIT 20");
    } catch (Exception ex) {
      return List.of();
    }
  }

  @GetMapping("/simulate-error")
  public ResponseEntity<Map<String, String>> simulateError() {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Simulated 500 error for monitoring verification"));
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
