package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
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
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000L));
    }
    return jdbcTemplate.queryForList(
        "SELECT id, name, description, category, price FROM menu_items ORDER BY id ASC");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    return jdbcTemplate.queryForList(
        "SELECT order_id AS orderId, customer_name AS customerName, items_json AS itemsJson, "
            + "total_amount AS totalAmount, status, created_at AS createdAt "
            + "FROM orders ORDER BY id DESC LIMIT 20");
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody Map<String, Object> body) {
    Object rawItems = body.getOrDefault("items", List.of());
    if (!(rawItems instanceof List<?> items) || items.isEmpty()) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Order must contain at least one item"));
    }

    String customerName = String.valueOf(body.getOrDefault("customerName", "Campus Guest"));
    int totalAmount = 0;
    for (Object itemObj : items) {
      if (itemObj instanceof Map<?, ?> itemMap) {
        Object priceObj = itemMap.get("price");
        Object qtyObj = itemMap.get("quantity");
        int price = priceObj instanceof Number n ? n.intValue() : 0;
        int qty = qtyObj instanceof Number n ? Math.max(1, n.intValue()) : 1;
        totalAmount += price * qty;
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson;
    try {
      itemsJson = objectMapper.writeValueAsString(items);
    } catch (JsonProcessingException e) {
      itemsJson = items.toString();
    }

    jdbcTemplate.update(
        "INSERT INTO orders (order_id, customer_name, items_json, total_amount, status) VALUES (?, ?, ?, ?, ?)",
        orderId,
        customerName,
        itemsJson,
        totalAmount,
        "CONFIRMED");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("customerName", customerName);
    response.put("totalAmount", totalAmount);
    response.put("status", "CONFIRMED");
    response.put("items", items);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return checkDbHealth();
  }

  ResponseEntity<Map<String, String>> checkDbHealth() {
    try {
      Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (result != null && result == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "down"));
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "down"));
    }
  }
}

@RestController
class HealthController {
  private final MenuController menuController;

  HealthController(MenuController menuController) {
    this.menuController = menuController;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return menuController.checkDbHealth();
  }
}
