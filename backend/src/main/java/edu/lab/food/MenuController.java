package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;

  @Value("${app.alert-test.enabled:false}")
  private boolean alertTestEnabled;

  public MenuController(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void initSchemaAndSeed() {
    jdbc.execute("""
        CREATE TABLE IF NOT EXISTS menu_items (
          id INT PRIMARY KEY,
          name VARCHAR(120) NOT NULL,
          price INT NOT NULL
        )
        """);

    jdbc.execute("""
        CREATE TABLE IF NOT EXISTS orders (
          id VARCHAR(64) PRIMARY KEY,
          items_json TEXT NOT NULL,
          total_amount INT NOT NULL,
          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
        """);

    Object[][] seedItems = {
      {1, "Dal Makhani & Naan Combo", 189},
      {2, "Shahi Paneer Roll", 159},
      {3, "Veg Dum Biryani Bowl", 199},
      {4, "Crispy Aloo Tikki Chaat", 109},
      {5, "Rose Falooda Cup", 129}
    };
    for (Object[] item : seedItems) {
      jdbc.update(
          "INSERT IGNORE INTO menu_items (id, name, price) VALUES (?, ?, ?)",
          item[0], item[1], item[2]);
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    return jdbc.query(
        "SELECT id, name, price FROM menu_items ORDER BY id ASC",
        (rs, rowNum) -> {
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("id", rs.getInt("id"));
          row.put("name", rs.getString("name"));
          row.put("price", rs.getInt("price"));
          return row;
        });
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    return jdbc.query(
        "SELECT id, items_json, total_amount, created_at FROM orders ORDER BY created_at DESC LIMIT 20",
        (rs, rowNum) -> {
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("orderId", rs.getString("id"));
          try {
            List<Map<String, Object>> items = objectMapper.readValue(
                rs.getString("items_json"), new TypeReference<>() {});
            row.put("items", items);
          } catch (Exception e) {
            row.put("items", List.of());
          }
          row.put("totalAmount", rs.getInt("total_amount"));
          Timestamp ts = rs.getTimestamp("created_at");
          row.put("createdAt", ts != null ? ts.toInstant().toString() : "");
          return row;
        });
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody Map<String, Object> body) {
    Object rawItems = body.getOrDefault("items", List.of());
    List<?> itemsList = rawItems instanceof List<?> l ? l : List.of();
    int total = 0;
    for (Object obj : itemsList) {
      if (obj instanceof Map<?, ?> m && m.get("price") instanceof Number n) {
        total += n.intValue();
      }
    }
    String orderId = "SFB-" + System.currentTimeMillis();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(itemsList);
    } catch (Exception e) {
      itemsJson = "[]";
    }

    jdbc.update(
        "INSERT INTO orders (id, items_json, total_amount) VALUES (?, ?, ?)",
        orderId, itemsJson, total);

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Order confirmed");
    response.put("orderId", orderId);
    response.put("items", itemsList);
    response.put("totalAmount", total);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    jdbc.queryForObject("SELECT 1", Integer.class);
    return Map.of("status", "ok", "service", "saffronbite-backend");
  }

  @GetMapping("/debug/slow")
  public ResponseEntity<Map<String, Object>> debugSlow(
      @RequestParam(defaultValue = "1800") long ms) throws InterruptedException {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Not found"));
    }
    long clamped = Math.max(100, Math.min(ms, 5000));
    Thread.sleep(clamped);
    return ResponseEntity.ok(Map.of("status", "ok", "sleptMs", clamped));
  }

  @GetMapping("/debug/simulate-error")
  public ResponseEntity<Map<String, Object>> debugSimulateError() {
    if (!alertTestEnabled) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "Not found"));
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Simulated 500 error for alert testing"));
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbc;

  HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    jdbc.queryForObject("SELECT 1", Integer.class);
    return Map.of("status", "ok", "service", "saffronbite-backend");
  }
}
