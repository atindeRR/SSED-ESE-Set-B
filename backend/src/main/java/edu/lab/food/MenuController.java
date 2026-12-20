package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  /**
   * Initializes menu_items and orders tables in MySQL and seeds default menu items if empty.
   */
  @PostConstruct
  public void initSchema() {
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS menu_items ("
            + "id INT PRIMARY KEY, "
            + "name VARCHAR(255) NOT NULL, "
            + "price INT NOT NULL"
            + ")");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS orders ("
            + "order_id VARCHAR(64) PRIMARY KEY, "
            + "items_json TEXT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
            + ")");

    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbcTemplate.update(
          "INSERT INTO menu_items (id, name, price) VALUES (1, 'Margherita Pizza', 249)");
      jdbcTemplate.update("INSERT INTO menu_items (id, name, price) VALUES (2, 'Veg Burger', 129)");
      jdbcTemplate.update(
          "INSERT INTO menu_items (id, name, price) VALUES (3, 'Pasta Alfredo', 199)");
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    List<Map<String, Object>> rows =
        jdbcTemplate.queryForList(
            "SELECT order_id, items_json, created_at FROM orders ORDER BY created_at DESC LIMIT 50");
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      List<Object> items = List.of();
      try {
        items =
            objectMapper.readValue(
                String.valueOf(row.get("items_json")), new TypeReference<List<Object>>() {});
      } catch (Exception ignored) {
      }
      Map<String, Object> entry = new LinkedHashMap<>();
      entry.put("orderId", row.get("order_id"));
      entry.put("items", items);
      entry.put("createdAt", String.valueOf(row.get("created_at")));
      result.add(entry);
    }
    return result;
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(
      @RequestBody(required = false) Map<String, Object> body) {
    if (body == null || !(body.get("items") instanceof List<?> items) || items.isEmpty()) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Order must contain a non-empty 'items' list"));
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    try {
      String itemsJson = objectMapper.writeValueAsString(items);
      jdbcTemplate.update(
          "INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    } catch (Exception ex) {
      return ResponseEntity.internalServerError()
          .body(Map.of("error", "Failed to persist order"));
    }

    return ResponseEntity.ok(
        Map.of("message", "Demo order received", "orderId", orderId, "items", items));
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, String>> handleInvalidJson() {
    return ResponseEntity.badRequest().body(Map.of("error", "Invalid JSON request body"));
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
