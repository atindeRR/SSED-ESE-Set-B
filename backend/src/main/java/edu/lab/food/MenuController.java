package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final Logger log = LoggerFactory.getLogger(MenuController.class);
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final AtomicBoolean schemaInitialized = new AtomicBoolean(false);

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void initOnStartup() {
    try {
      ensureSchema();
    } catch (Exception ex) {
      log.warn("Database schema initialization deferred (MySQL may still be starting): {}", ex.getMessage());
    }
  }

  private synchronized void ensureSchema() {
    if (schemaInitialized.get()) {
      return;
    }
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS menu_items ("
            + "id INT PRIMARY KEY, "
            + "name VARCHAR(120) NOT NULL, "
            + "price INT NOT NULL"
            + ")");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS orders ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
            + "order_id VARCHAR(64) NOT NULL UNIQUE, "
            + "items_json TEXT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
            + ")");
    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count == null || count == 0) {
      jdbcTemplate.update("INSERT INTO menu_items (id, name, price) VALUES (1, 'Margherita Pizza', 249)");
      jdbcTemplate.update("INSERT INTO menu_items (id, name, price) VALUES (2, 'Veg Burger', 129)");
      jdbcTemplate.update("INSERT INTO menu_items (id, name, price) VALUES (3, 'Pasta Alfredo', 199)");
    }
    schemaInitialized.set(true);
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    ensureSchema();
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    ensureSchema();
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(items);
    } catch (JsonProcessingException ex) {
      itemsJson = "[]";
    }
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureSchema();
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
