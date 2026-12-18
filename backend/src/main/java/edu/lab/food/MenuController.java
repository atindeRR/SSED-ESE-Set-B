package edu.lab.food;

import jakarta.annotation.PostConstruct;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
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
  private volatile boolean schemaInitialized = false;

  private static final List<Map<String, Object>> DEFAULT_MENU = List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199));

  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @PostConstruct
  public void initSchema() {
    ensureSchema();
  }

  private synchronized void ensureSchema() {
    if (schemaInitialized) {
      return;
    }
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
            items_summary VARCHAR(500) NOT NULL,
            total_amount INT NOT NULL,
            created_at TIMESTAMP NOT NULL
          )
          """);
      Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
      if (count != null && count == 0) {
        for (Map<String, Object> item : DEFAULT_MENU) {
          jdbcTemplate.update(
              "INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)",
              item.get("id"), item.get("name"), item.get("price"));
        }
      }
      schemaInitialized = true;
    } catch (Exception ex) {
      log.warn("Database schema initialization deferred: {}", ex.getMessage());
    }
  }

  @GetMapping("/menu")
  public ResponseEntity<?> menu(
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", defaultValue = "false") boolean fail) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 15000));
    }
    if (fail) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated server error"));
    }
    ensureSchema();
    if (schemaInitialized) {
      try {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT id, name, price FROM menu_items ORDER BY id");
        return ResponseEntity.ok(rows);
      } catch (Exception ex) {
        log.warn("Falling back to default menu: {}", ex.getMessage());
      }
    }
    return ResponseEntity.ok(DEFAULT_MENU);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureSchema();
    if (!schemaInitialized) {
      return List.of();
    }
    return jdbcTemplate.queryForList(
        "SELECT order_id AS orderId, items_summary AS itemsSummary, total_amount AS totalAmount, created_at AS createdAt "
            + "FROM orders ORDER BY created_at DESC LIMIT 20");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    ensureSchema();
    String orderId = "FOOD-" + System.currentTimeMillis();
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> items = (List<Map<String, Object>>) body.getOrDefault("items", List.of());
    int total = 0;
    List<String> names = new ArrayList<>();
    for (Map<String, Object> item : items) {
      Object nameObj = item.get("name");
      if (nameObj != null) {
        names.add(String.valueOf(nameObj));
      }
      Object priceObj = item.get("price");
      if (priceObj instanceof Number num) {
        total += num.intValue();
      }
    }
    String summary = names.isEmpty() ? "Demo Item" : String.join(", ", names);

    if (schemaInitialized) {
      try {
        jdbcTemplate.update(
            "INSERT INTO orders (order_id, items_summary, total_amount, created_at) VALUES (?, ?, ?, ?)",
            orderId, summary, total, Timestamp.from(Instant.now()));
      } catch (Exception ex) {
        log.warn("Could not persist order {}: {}", orderId, ex.getMessage());
      }
    }

    return Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items,
        "totalAmount", total);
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
