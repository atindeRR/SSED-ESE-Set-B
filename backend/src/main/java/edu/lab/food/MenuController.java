package edu.lab.food;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final AtomicBoolean tableInitialized = new AtomicBoolean(false);

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  private void ensureOrdersTable() {
    if (tableInitialized.get()) {
      return;
    }
    synchronized (this) {
      if (!tableInitialized.get()) {
        jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS orders (" +
          "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
          "order_id VARCHAR(64) NOT NULL, " +
          "items_summary VARCHAR(512) NOT NULL, " +
          "total_amount INT NOT NULL DEFAULT 0, " +
          "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        tableInitialized.set(true);
      }
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(required = false) Long delayMs)
      throws InterruptedException {
    if (delayMs != null && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000L));
    }
    return menu;
  }

  @SuppressWarnings("unchecked")
  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    List<Map<String, Object>> items =
        (List<Map<String, Object>>) body.getOrDefault("items", List.of());

    int total = 0;
    List<String> itemNames = new ArrayList<>();
    for (Map<String, Object> item : items) {
      Object nameObj = item.get("name");
      if (nameObj != null) {
        itemNames.add(String.valueOf(nameObj));
      }
      Object priceObj = item.get("price");
      if (priceObj instanceof Number num) {
        total += num.intValue();
      }
    }
    String summary = itemNames.isEmpty() ? "Demo Item" : String.join(", ", itemNames);

    boolean persisted = false;
    try {
      ensureOrdersTable();
      jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_summary, total_amount) VALUES (?, ?, ?)",
        orderId, summary, total);
      persisted = true;
    } catch (Exception ex) {
      // Keep API functional even if database initialization is still settling
      persisted = false;
    }

    return Map.of(
      "message", "Demo order received",
      "orderId", orderId,
      "items", items,
      "persisted", persisted);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureOrdersTable();
    return jdbcTemplate.queryForList(
      "SELECT id, order_id, items_summary, total_amount, created_at FROM orders ORDER BY id DESC LIMIT 50");
  }

  @GetMapping("/simulate-error")
  public Map<String, String> simulateError() {
    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated server error");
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
