package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.*;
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

  public MenuController(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void initSchema() {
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
    if (count == null || count == 0) {
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 1, "Margherita Pizza", 249);
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 2, "Veg Burger", 129);
      jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)", 3, "Pasta Alfredo", 199);
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    return jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) throws Exception {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    return jdbc.queryForList(
        "SELECT order_id, items_json, created_at FROM orders ORDER BY created_at DESC LIMIT 20");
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
