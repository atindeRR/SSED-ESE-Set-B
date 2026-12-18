package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;

  public MenuController(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    return jdbc.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    return jdbc.queryForList(
        "SELECT id, order_id AS orderId, items_json AS itemsJson, created_at AS createdAt FROM orders ORDER BY id DESC");
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body)
      throws JsonProcessingException {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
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
