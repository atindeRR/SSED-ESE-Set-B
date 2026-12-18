package edu.lab.food;

import java.sql.ResultSet;
import java.util.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

@Component
class DatabaseInitializer implements CommandLineRunner {
  private final JdbcTemplate jdbcTemplate;
  private volatile boolean initialized = false;

  DatabaseInitializer(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public void run(String... args) {
    try {
      initSchemaAndSeed();
    } catch (Exception ex) {
      System.err.println("Database not ready during startup, will initialize on demand: " + ex.getMessage());
    }
  }

  synchronized void initSchemaAndSeed() {
    if (initialized) {
      return;
    }
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS menu_items ("
            + "id INT PRIMARY KEY AUTO_INCREMENT, "
            + "name VARCHAR(120) NOT NULL, "
            + "price INT NOT NULL)");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS orders ("
            + "id BIGINT PRIMARY KEY AUTO_INCREMENT, "
            + "order_id VARCHAR(64) NOT NULL, "
            + "items_summary VARCHAR(500) NOT NULL, "
            + "total_amount INT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Margherita Pizza", 249);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Veg Burger", 129);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Pasta Alfredo", 199);
    }
    initialized = true;
  }
}

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final DatabaseInitializer initializer;

  public MenuController(JdbcTemplate jdbcTemplate, DatabaseInitializer initializer) {
    this.jdbcTemplate = jdbcTemplate;
    this.initializer = initializer;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(name = "delayMs", defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    initializer.initSchemaAndSeed();
    return jdbcTemplate.query(
        "SELECT id, name, price FROM menu_items ORDER BY id ASC",
        (ResultSet rs, int rowNum) ->
            Map.of(
                "id", rs.getInt("id"),
                "name", rs.getString("name"),
                "price", rs.getInt("price")));
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    initializer.initSchemaAndSeed();
    return jdbcTemplate.query(
        "SELECT order_id, items_summary, total_amount, created_at FROM orders ORDER BY id DESC LIMIT 20",
        (ResultSet rs, int rowNum) ->
            Map.of(
                "orderId", rs.getString("order_id"),
                "itemsSummary", rs.getString("items_summary"),
                "totalAmount", rs.getInt("total_amount"),
                "createdAt", String.valueOf(rs.getTimestamp("created_at"))));
  }

  @PostMapping("/orders")
  public Map<String, Object> order(
      @RequestBody Map<String, Object> body,
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    initializer.initSchemaAndSeed();

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> items =
        (List<Map<String, Object>>) body.getOrDefault("items", List.of());

    int total = 0;
    List<String> names = new ArrayList<>();
    for (Map<String, Object> item : items) {
      Object nameObj = item.get("name");
      Object priceObj = item.get("price");
      if (nameObj != null) {
        names.add(String.valueOf(nameObj));
      }
      if (priceObj instanceof Number num) {
        total += num.intValue();
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    String summary = names.isEmpty() ? "Demo Item" : String.join(", ", names);
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_summary, total_amount) VALUES (?, ?, ?)",
        orderId,
        summary,
        total);

    return Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items,
        "totalAmount", total);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (one != null && one == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "degraded", "database", "down"));
    }
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(Map.of("status", "degraded", "database", "down"));
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbcTemplate;

  HealthController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (one != null && one == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "degraded", "database", "down"));
    }
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(Map.of("status", "degraded", "database", "down"));
  }
}
