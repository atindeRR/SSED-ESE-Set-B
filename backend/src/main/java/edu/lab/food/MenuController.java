package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final Logger log = LoggerFactory.getLogger(MenuController.class);

  private final List<Map<String, Object>> fallbackMenu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
  ));

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final AtomicBoolean schemaInitialized = new AtomicBoolean(false);

  public MenuController(ObjectProvider<JdbcTemplate> jdbcProvider, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcProvider.getIfAvailable();
    this.objectMapper = objectMapper;
  }

  private synchronized void ensureSchema() {
    if (schemaInitialized.get() || jdbcTemplate == null) {
      return;
    }
    jdbcTemplate.execute(
      "CREATE TABLE IF NOT EXISTS menu_items (" +
      "id INT PRIMARY KEY, name VARCHAR(120) NOT NULL, price INT NOT NULL)"
    );
    jdbcTemplate.execute(
      "CREATE TABLE IF NOT EXISTS orders (" +
      "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
      "order_id VARCHAR(64) NOT NULL UNIQUE, " +
      "items_json TEXT NOT NULL, " +
      "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
    );
    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      for (Map<String, Object> item : fallbackMenu) {
        jdbcTemplate.update(
          "INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)",
          item.get("id"), item.get("name"), item.get("price")
        );
      }
      log.info("Seeded default menu items into MySQL.");
    }
    schemaInitialized.set(true);
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs) {
    if (delayMs > 0) {
      try {
        Thread.sleep(Math.min(delayMs, 10000));
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    if (jdbcTemplate != null) {
      try {
        ensureSchema();
        return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
      } catch (Exception ex) {
        log.warn("Falling back to in-memory menu because MySQL query failed: {}", ex.getMessage());
      }
    }
    return fallbackMenu;
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    if (jdbcTemplate != null) {
      ensureSchema();
      return jdbcTemplate.queryForList(
        "SELECT id, order_id AS orderId, items_json AS itemsJson, created_at AS createdAt " +
        "FROM orders ORDER BY id DESC LIMIT 50"
      );
    }
    return List.of();
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    boolean persisted = false;
    if (jdbcTemplate != null) {
      try {
        ensureSchema();
        String itemsJson = objectMapper.writeValueAsString(items);
        jdbcTemplate.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
        persisted = true;
        log.info("Order {} persisted to MySQL.", orderId);
      } catch (Exception ex) {
        log.warn("Failed to persist order {} to MySQL: {}", orderId, ex.getMessage());
      }
    }
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("items", items);
    response.put("persisted", persisted);
    return response;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return HealthController.checkHealth(jdbcTemplate);
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbcTemplate;

  HealthController(ObjectProvider<JdbcTemplate> jdbcProvider) {
    this.jdbcTemplate = jdbcProvider.getIfAvailable();
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return checkHealth(jdbcTemplate);
  }

  static Map<String, String> checkHealth(JdbcTemplate jdbcTemplate) {
    String dbStatus = "NOT_CONFIGURED";
    if (jdbcTemplate != null) {
      try {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        dbStatus = (one != null && one == 1) ? "UP" : "DOWN";
      } catch (Exception ex) {
        dbStatus = "DOWN";
      }
    }
    Map<String, String> result = new LinkedHashMap<>();
    result.put("status", "ok");
    result.put("database", dbStatus);
    return result;
  }
}
