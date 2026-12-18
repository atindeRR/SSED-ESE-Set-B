package edu.lab.food;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
  private final List<Map<String, Object>> fallbackMenu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @PostConstruct
  void initSchema() {
    ensureTables();
  }

  private synchronized boolean ensureTables() {
    try {
      jdbcTemplate.execute("""
          CREATE TABLE IF NOT EXISTS menu_items (
            id INT PRIMARY KEY,
            name VARCHAR(120) NOT NULL,
            price INT NOT NULL
          )
          """);
      jdbcTemplate.execute("""
          CREATE TABLE IF NOT EXISTS orders (
            order_id VARCHAR(64) PRIMARY KEY,
            items_json TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
          )
          """);
      Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
      if (count != null && count == 0) {
        for (Map<String, Object> item : fallbackMenu) {
          jdbcTemplate.update(
              "INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)",
              item.get("id"), item.get("name"), item.get("price"));
        }
      }
      return true;
    } catch (Exception ex) {
      log.warn("MySQL schema init deferred: {}", ex.getMessage());
      return false;
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    if (ensureTables()) {
      try {
        return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
      } catch (Exception ex) {
        log.warn("Falling back to in-memory menu: {}", ex.getMessage());
      }
    }
    return fallbackMenu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    if (ensureTables()) {
      try {
        jdbcTemplate.update(
            "INSERT INTO orders (order_id, items_json) VALUES (?, ?)",
            orderId, String.valueOf(items));
      } catch (Exception ex) {
        log.warn("Could not persist order to MySQL: {}", ex.getMessage());
      }
    }
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    if (ensureTables()) {
      try {
        return jdbcTemplate.queryForList(
            "SELECT order_id, items_json, created_at FROM orders ORDER BY created_at DESC LIMIT 20");
      } catch (Exception ex) {
        log.warn("Could not query orders from MySQL: {}", ex.getMessage());
      }
    }
    return List.of();
  }

  @GetMapping("/simulate/slow")
  public Map<String, Object> simulateSlow(@RequestParam(defaultValue = "1500") long delayMs)
      throws InterruptedException {
    long boundedDelay = Math.max(0, Math.min(delayMs, 5000));
    Thread.sleep(boundedDelay);
    return Map.of("status", "delayed", "delayMs", boundedDelay);
  }

  @GetMapping("/simulate/error")
  public ResponseEntity<Map<String, String>> simulateError() {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("status", "error", "message", "Simulated 500 error for monitoring verification"));
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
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
    String dbStatus = "down";
    try {
      jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      dbStatus = "up";
    } catch (Exception ignored) {
      // Keep /health returning 200 so container/pod probes stay stable during DB startup
    }
    return Map.of("status", "ok", "database", dbStatus);
  }
}
