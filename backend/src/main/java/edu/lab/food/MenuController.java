package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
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

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final AtomicBoolean schemaInitialized = new AtomicBoolean(false);

  private final List<Map<String, Object>> fallbackMenu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
  ));

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  private synchronized void ensureSchema() {
    if (schemaInitialized.get()) {
      return;
    }
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS menu_items (
          id INT AUTO_INCREMENT PRIMARY KEY,
          name VARCHAR(120) NOT NULL UNIQUE,
          price INT NOT NULL
        )
        """);
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS orders (
          id INT AUTO_INCREMENT PRIMARY KEY,
          order_ref VARCHAR(64) NOT NULL UNIQUE,
          items_json TEXT NOT NULL,
          total_amount INT NOT NULL,
          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
        """);
    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Margherita Pizza", 249);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Veg Burger", 129);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Pasta Alfredo", 199);
    }
    schemaInitialized.set(true);
  }

  @GetMapping("/menu")
  public ResponseEntity<?> menu(
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", defaultValue = "false") boolean fail) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    if (fail) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated server error for monitoring verification"));
    }
    try {
      ensureSchema();
      List<Map<String, Object>> rows = jdbcTemplate.queryForList(
          "SELECT id, name, price FROM menu_items ORDER BY id ASC");
      return ResponseEntity.ok(rows);
    } catch (Exception ex) {
      return ResponseEntity.ok(fallbackMenu);
    }
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(
      @RequestBody(required = false) Map<String, Object> body,
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", defaultValue = "false") boolean fail) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    if (fail) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated order processing error"));
    }

    Object rawItems = body != null ? body.getOrDefault("items", List.of()) : List.of();
    String orderId = "FOOD-" + System.currentTimeMillis();
    int totalAmount = calculateTotal(rawItems);
    boolean persisted = false;

    try {
      ensureSchema();
      String itemsJson = objectMapper.writeValueAsString(rawItems);
      jdbcTemplate.update(
          "INSERT INTO orders (order_ref, items_json, total_amount) VALUES (?, ?, ?)",
          orderId, itemsJson, totalAmount);
      persisted = true;
    } catch (Exception ignored) {
      persisted = false;
    }

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("totalAmount", totalAmount);
    response.put("items", rawItems);
    response.put("persisted", persisted);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/orders")
  public ResponseEntity<List<Map<String, Object>>> orders() {
    try {
      ensureSchema();
      List<Map<String, Object>> rows = jdbcTemplate.queryForList(
          "SELECT id, order_ref AS orderId, items_json AS itemsJson, total_amount AS totalAmount, created_at AS createdAt "
              + "FROM orders ORDER BY id DESC LIMIT 10");
      return ResponseEntity.ok(rows);
    } catch (Exception ex) {
      return ResponseEntity.ok(List.of());
    }
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return checkHealth();
  }

  private Map<String, String> checkHealth() {
    try {
      jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      return Map.of("status", "ok", "database", "connected");
    } catch (Exception ex) {
      return Map.of("status", "ok", "database", "initializing");
    }
  }

  private int calculateTotal(Object rawItems) {
    if (!(rawItems instanceof List<?> list)) {
      return 0;
    }
    int sum = 0;
    for (Object item : list) {
      if (item instanceof Map<?, ?> map && map.get("price") instanceof Number num) {
        sum += num.intValue();
      }
    }
    return sum;
  }
}

@RestController
class HealthController {

  private final JdbcTemplate jdbcTemplate;

  HealthController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    try {
      jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      return Map.of("status", "ok", "database", "connected");
    } catch (Exception ex) {
      return Map.of("status", "ok", "database", "initializing");
    }
  }
}
