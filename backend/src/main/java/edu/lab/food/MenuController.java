package edu.lab.food;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final Logger log = LoggerFactory.getLogger(MenuController.class);

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  @Autowired(required = false)
  private JdbcTemplate jdbcTemplate;

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10_000L));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    boolean persisted = persistOrder(orderId, String.valueOf(items));
    return Map.of(
      "message", "Demo order received",
      "orderId", orderId,
      "persisted", persisted,
      "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    if (jdbcTemplate == null) {
      return List.of();
    }
    try {
      ensureOrdersTable();
      return jdbcTemplate.queryForList(
        "SELECT order_id, items_summary, created_at FROM demo_orders ORDER BY id DESC LIMIT 50");
    } catch (Exception ex) {
      log.warn("Unable to query demo_orders from MySQL: {}", ex.getMessage());
      return List.of();
    }
  }

  @GetMapping("/simulate-error")
  public void simulateError() {
    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated server error for monitoring test");
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  private boolean persistOrder(String orderId, String itemsSummary) {
    if (jdbcTemplate == null) {
      return false;
    }
    try {
      ensureOrdersTable();
      String truncated = itemsSummary.length() > 1000 ? itemsSummary.substring(0, 1000) : itemsSummary;
      jdbcTemplate.update(
        "INSERT INTO demo_orders (order_id, items_summary) VALUES (?, ?)",
        orderId,
        truncated);
      return true;
    } catch (Exception ex) {
      log.warn("Order {} could not be persisted to MySQL: {}", orderId, ex.getMessage());
      return false;
    }
  }

  private void ensureOrdersTable() {
    jdbcTemplate.execute(
      "CREATE TABLE IF NOT EXISTS demo_orders ("
        + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
        + "order_id VARCHAR(64) NOT NULL, "
        + "items_summary VARCHAR(1024), "
        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
