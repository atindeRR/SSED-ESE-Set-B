package edu.lab.food;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  private void ensureOrdersTable() {
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS demo_orders ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
            + "order_id VARCHAR(64) NOT NULL, "
            + "items_json TEXT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", required = false, defaultValue = "false") boolean fail)
      throws InterruptedException {
    if (delayMs > 0 && delayMs <= 10000) {
      Thread.sleep(delayMs);
    }
    if (fail) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Simulated error for monitoring");
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    if (Boolean.TRUE.equals(body.get("simulateError"))) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Simulated order error for monitoring");
    }
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    try {
      ensureOrdersTable();
      jdbcTemplate.update(
          "INSERT INTO demo_orders (order_id, items_json) VALUES (?, ?)",
          orderId,
          items.toString());
    } catch (Exception ignored) {
      // Keep demo ordering functional even if database initialization is still in progress
    }
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    try {
      ensureOrdersTable();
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
