package edu.lab.food;

import jakarta.annotation.PostConstruct;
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
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  @Autowired(required = false)
  private JdbcTemplate jdbcTemplate;

  @PostConstruct
  public void initDb() {
    if (jdbcTemplate == null) {
      return;
    }
    try {
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS demo_orders ("
              + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
              + "order_id VARCHAR(64) NOT NULL, "
              + "items_json TEXT NOT NULL, "
              + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
    } catch (Exception ignored) {
      // Allow startup even if DB schema initialization is retried on first order
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(required = false) Long delayMs)
      throws InterruptedException {
    if (delayMs != null && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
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
        initDb();
        jdbcTemplate.update(
            "INSERT INTO demo_orders (order_id, items_json) VALUES (?, ?)",
            orderId,
            String.valueOf(items));
        persisted = true;
      } catch (Exception ignored) {
        persisted = false;
      }
    }
    return Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items,
        "persisted", persisted);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    if (jdbcTemplate == null) {
      return List.of();
    }
    try {
      initDb();
      return jdbcTemplate.queryForList(
          "SELECT order_id, items_json, created_at FROM demo_orders ORDER BY id DESC LIMIT 20");
    } catch (Exception e) {
      return List.of();
    }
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
