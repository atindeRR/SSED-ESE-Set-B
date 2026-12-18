package edu.lab.food;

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

  public MenuController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @PostConstruct
  void initSchema() {
    for (int attempt = 1; attempt <= 10; attempt++) {
      try {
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
            order_id VARCHAR(64) NOT NULL,
            items_json TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
          )
          """);
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
        if (count == null || count == 0) {
          jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (1, 'Margherita Pizza', 249)");
          jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (2, 'Veg Burger', 129)");
          jdbc.update("INSERT INTO menu_items (id, name, price) VALUES (3, 'Pasta Alfredo', 199)");
        }
        return;
      } catch (Exception ex) {
        if (attempt == 10) {
          throw ex;
        }
        try {
          Thread.sleep(3000L);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return;
        }
      }
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    return jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    return jdbc.queryForList("SELECT id, order_id AS orderId, items_json AS items, created_at AS createdAt FROM orders ORDER BY id DESC LIMIT 20");
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(
      @RequestBody Map<String, Object> body,
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", required = false, defaultValue = "false") boolean fail)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    if (fail) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated server error"));
    }
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, String.valueOf(items));
    return ResponseEntity.ok(Map.of("message", "Demo order received", "orderId", orderId, "items", items));
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    jdbc.queryForObject("SELECT 1", Integer.class);
    return Map.of("status", "ok");
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbc;

  HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    jdbc.queryForObject("SELECT 1", Integer.class);
    return Map.of("status", "ok");
  }
}
