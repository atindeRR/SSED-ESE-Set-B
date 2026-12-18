package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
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
  private volatile boolean schemaInitialized = false;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  private synchronized void ensureSchema() {
    if (schemaInitialized) {
      return;
    }
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS menu_items ("
            + "id INT PRIMARY KEY, "
            + "name VARCHAR(255) NOT NULL, "
            + "price INT NOT NULL"
            + ")");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS orders ("
            + "order_id VARCHAR(64) PRIMARY KEY, "
            + "items_json TEXT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
            + ")");

    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbcTemplate.update(
          "INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?), (?, ?, ?), (?, ?, ?)",
          1, "Margherita Pizza", 249,
          2, "Veg Burger", 129,
          3, "Pasta Alfredo", 199);
    }
    schemaInitialized = true;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    ensureSchema();
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body)
      throws JsonProcessingException {
    ensureSchema();
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    ensureSchema();
    return jdbcTemplate.queryForList(
        "SELECT order_id, items_json, created_at FROM orders ORDER BY created_at DESC LIMIT 50");
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return checkDbHealth();
  }

  ResponseEntity<Map<String, String>> checkDbHealth() {
    try {
      Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (result != null && result == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "down"));
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "down"));
    }
  }
}

@RestController
class HealthController {
  private final MenuController menuController;

  HealthController(MenuController menuController) {
    this.menuController = menuController;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return menuController.checkDbHealth();
  }
}
