package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.sql.Timestamp;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final Logger log = LoggerFactory.getLogger(MenuController.class);
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void initDatabase() {
    for (int attempt = 1; attempt <= 15; attempt++) {
      try {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS menu_items ("
                + "id INT PRIMARY KEY AUTO_INCREMENT, "
                + "name VARCHAR(255) NOT NULL, "
                + "price INT NOT NULL)");
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS orders ("
                + "id BIGINT PRIMARY KEY AUTO_INCREMENT, "
                + "order_id VARCHAR(64) NOT NULL UNIQUE, "
                + "items_json TEXT NOT NULL, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
        if (count != null && count == 0) {
          jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Margherita Pizza", 249);
          jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Veg Burger", 129);
          jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Pasta Alfredo", 199);
        }
        log.info("MySQL schema verified and initialized successfully.");
        return;
      } catch (Exception ex) {
        log.warn("Waiting for MySQL initialization (attempt {}/15): {}", attempt, ex.getMessage());
        try {
          Thread.sleep(2000);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return;
        }
      }
    }
    log.error("Failed to initialize MySQL schema after 15 attempts.");
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id ASC");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    List<Map<String, Object>> rows =
        jdbcTemplate.queryForList(
            "SELECT order_id, items_json, created_at FROM orders ORDER BY id DESC LIMIT 50");
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("orderId", row.get("order_id"));
      Object rawItems = row.get("items_json");
      try {
        List<Map<String, Object>> parsed =
            objectMapper.readValue(String.valueOf(rawItems), new TypeReference<>() {});
        item.put("items", parsed);
      } catch (Exception e) {
        item.put("items", List.of());
      }
      Object ts = row.get("created_at");
      item.put("createdAt", ts instanceof Timestamp ? ts.toString() : String.valueOf(ts));
      result.add(item);
    }
    return result;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    Object itemsObj = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(itemsObj);
    } catch (Exception e) {
      itemsJson = "[]";
    }
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", itemsObj);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return checkDbHealth(jdbcTemplate);
  }

  /** Controlled latency endpoint for testing Prometheus/Grafana >1s latency alerting without disrupting normal routes. */
  @GetMapping("/latency-test")
  public Map<String, Object> latencyTest(@RequestParam(defaultValue = "1200") long delayMs)
      throws InterruptedException {
    long bounded = Math.min(Math.max(delayMs, 0), 5000);
    Thread.sleep(bounded);
    return Map.of("status", "ok", "simulatedDelayMs", bounded);
  }

  static ResponseEntity<Map<String, String>> checkDbHealth(JdbcTemplate jdbc) {
    try {
      Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
      if (one != null && one == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "connected"));
      }
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "unhealthy", "database", "disconnected"));
    }
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(Map.of("status", "unhealthy", "database", "unknown"));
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
    return MenuController.checkDbHealth(jdbcTemplate);
  }
}
