package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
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

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbcTemplate.queryForList(
        "SELECT id, name, category, description, price FROM menu_items ORDER BY id ASC");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
        "SELECT id, order_code, customer_name, items_json, total_amount, status, created_at "
            + "FROM orders ORDER BY id DESC LIMIT 25");
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> entry = new LinkedHashMap<>();
      entry.put("id", row.get("id"));
      entry.put("orderId", row.get("order_code"));
      entry.put("customerName", row.get("customer_name"));
      entry.put("totalAmount", row.get("total_amount"));
      entry.put("status", row.get("status"));
      entry.put("createdAt", String.valueOf(row.get("created_at")));
      try {
        List<Map<String, Object>> items = objectMapper.readValue(
            String.valueOf(row.get("items_json")),
            new TypeReference<List<Map<String, Object>>>() {});
        entry.put("items", items);
      } catch (Exception e) {
        entry.put("items", List.of());
      }
      result.add(entry);
    }
    return result;
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody Map<String, Object> body) {
    Object rawItems = body.getOrDefault("items", List.of());
    List<Map<String, Object>> items = new ArrayList<>();
    if (rawItems instanceof List<?> rawList) {
      for (Object obj : rawList) {
        if (obj instanceof Map<?, ?> mapObj) {
          Map<String, Object> itemMap = new LinkedHashMap<>();
          mapObj.forEach((k, v) -> itemMap.put(String.valueOf(k), v));
          items.add(itemMap);
        }
      }
    }
    if (items.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("error", "Order must contain at least one item"));
    }

    int totalAmount = 0;
    for (Map<String, Object> item : items) {
      int price = toInt(item.get("price"), 0);
      int qty = Math.max(1, toInt(item.get("quantity"), 1));
      totalAmount += price * qty;
    }

    String customerName = String.valueOf(body.getOrDefault("customerName", "Guest Customer")).trim();
    if (customerName.isEmpty()) {
      customerName = "Guest Customer";
    }
    String orderCode =
        "FOOD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(items);
    } catch (Exception e) {
      itemsJson = "[]";
    }

    jdbcTemplate.update(
        "INSERT INTO orders (order_code, customer_name, items_json, total_amount, status) VALUES (?, ?, ?, ?, ?)",
        orderCode, customerName, itemsJson, totalAmount, "CONFIRMED");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderCode);
    response.put("customerName", customerName);
    response.put("totalAmount", totalAmount);
    response.put("status", "CONFIRMED");
    response.put("items", items);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok", "service", "food-ordering-backend");
  }

  private int toInt(Object val, int fallback) {
    if (val instanceof Number n) {
      return n.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(val));
    } catch (Exception e) {
      return fallback;
    }
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok", "service", "food-ordering-backend");
  }
}
