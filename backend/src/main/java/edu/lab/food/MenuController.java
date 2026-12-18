package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private volatile boolean ordersTableInitialized = false;

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  private void ensureOrdersTable() {
    if (!ordersTableInitialized) {
      synchronized (this) {
        if (!ordersTableInitialized) {
          jdbcTemplate.execute(
              "CREATE TABLE IF NOT EXISTS orders ("
                  + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                  + "order_id VARCHAR(64) NOT NULL, "
                  + "items_json TEXT NOT NULL, "
                  + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
          ordersTableInitialized = true;
        }
      }
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", defaultValue = "0") long delayMs) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000L));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) throws JsonProcessingException {
    if (body.containsKey("items") && body.get("items") == null) {
      throw new IllegalStateException("Order items must not be null");
    }
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    ensureOrdersTable();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbcTemplate.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items,
        "persisted", true);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureOrdersTable();
    return jdbcTemplate.queryForList(
        "SELECT id, order_id, items_json, created_at FROM orders ORDER BY id DESC LIMIT 50");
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
