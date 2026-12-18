package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.beans.factory.ObjectProvider;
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

  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final ObjectMapper objectMapper;
  private volatile boolean ordersTableReady = false;

  public MenuController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider, ObjectMapper objectMapper) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.objectMapper = objectMapper;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) throws JsonProcessingException {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();

    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc != null) {
      ensureOrdersTable(jdbc);
      String itemsJson = objectMapper.writeValueAsString(items);
      jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    }

    return Map.of(
        "message", "Demo order received",
        "orderId", orderId,
        "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return List.of();
    }
    ensureOrdersTable(jdbc);
    return jdbc.queryForList(
        "SELECT order_id AS orderId, items_json AS itemsJson, created_at AS createdAt FROM orders ORDER BY created_at DESC LIMIT 50");
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  private void ensureOrdersTable(JdbcTemplate jdbc) {
    if (ordersTableReady) {
      return;
    }
    synchronized (this) {
      if (!ordersTableReady) {
        jdbc.execute(
            "CREATE TABLE IF NOT EXISTS orders ("
                + "order_id VARCHAR(64) PRIMARY KEY, "
                + "items_json TEXT NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        ordersTableReady = true;
      }
    }
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
