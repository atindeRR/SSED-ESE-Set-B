package edu.lab.food;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
  ));

  @Autowired(required = false)
  private JdbcTemplate jdbcTemplate;

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    boolean persisted = false;
    if (jdbcTemplate != null) {
      try {
        jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS orders (" +
          "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
          "order_id VARCHAR(64) NOT NULL, " +
          "items_json TEXT NOT NULL, " +
          "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
          "INSERT INTO orders (order_id, items_json) VALUES (?, ?)",
          orderId,
          String.valueOf(items)
        );
        persisted = true;
      } catch (Exception ignored) {
        // Keep demo order endpoint resilient if DB is still initializing
      }
    }
    return Map.of(
      "message", "Demo order received",
      "orderId", orderId,
      "items", items,
      "persisted", persisted
    );
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    Map<String, Object> res = new LinkedHashMap<>();
    res.put("status", "ok");
    if (jdbcTemplate != null) {
      try {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        res.put("database", one != null && one == 1 ? "up" : "unknown");
      } catch (Exception e) {
        res.put("database", "down");
      }
    }
    return res;
  }
}

@RestController
class HealthController {
  @Autowired(required = false)
  private JdbcTemplate jdbcTemplate;

  @GetMapping("/health")
  public Map<String, Object> health() {
    Map<String, Object> res = new LinkedHashMap<>();
    res.put("status", "ok");
    if (jdbcTemplate != null) {
      try {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        res.put("database", one != null && one == 1 ? "up" : "unknown");
      } catch (Exception e) {
        res.put("database", "down");
      }
    }
    return res;
  }
}
