package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private volatile boolean schemaInitialized = false;

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)));

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void initSchema() {
    ensureTable();
  }

  private synchronized void ensureTable() {
    if (schemaInitialized) {
      return;
    }
    try {
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS food_orders ("
              + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
              + "order_id VARCHAR(64) NOT NULL UNIQUE, "
              + "items_json TEXT NOT NULL, "
              + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
      schemaInitialized = true;
    } catch (Exception ignored) {
      // Table creation will be retried when database becomes reachable.
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    return menu;
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    ensureTable();
    return jdbcTemplate.queryForList(
        "SELECT id, order_id, items_json, created_at FROM food_orders ORDER BY id DESC LIMIT 50");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body)
      throws JsonProcessingException {
    ensureTable();
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbcTemplate.update(
        "INSERT INTO food_orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return HealthController.checkDatabase(jdbcTemplate);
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
    return checkDatabase(jdbcTemplate);
  }

  static ResponseEntity<Map<String, String>> checkDatabase(JdbcTemplate jdbcTemplate) {
    try {
      Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (result != null && result == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "degraded", "database", "down"));
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "unreachable"));
    }
  }
}
