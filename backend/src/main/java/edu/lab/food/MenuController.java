package edu.lab.food;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private final JdbcTemplate jdbc;

  public MenuController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));

  private void ensureSchema() {
    jdbc.execute("CREATE TABLE IF NOT EXISTS orders (" +
        "order_id VARCHAR(64) PRIMARY KEY, " +
        "items_json TEXT NOT NULL, " +
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  }

  @GetMapping("/menu")
  public List<Map<String,Object>> menu() {
    return menu;
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    ensureSchema();
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson = items.toString();
    jdbc.update("INSERT INTO orders (order_id, items_json) VALUES (?, ?)", orderId, itemsJson);
    Map<String,Object> result = new LinkedHashMap<>();
    result.put("message", "Demo order received and persisted");
    result.put("orderId", orderId);
    result.put("items", items);
    return result;
  }

  // Convenience endpoint used to verify database persistence from the API.
  @GetMapping("/orders")
  public List<Map<String,Object>> orders() {
    ensureSchema();
    return jdbc.queryForList("SELECT order_id, items_json, created_at FROM orders ORDER BY created_at DESC LIMIT 50");
  }

  @GetMapping("/health")
  public Map<String,String> apiHealth() {
    return Map.of("status", "ok");
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String,String> health() {
    return Map.of("status", "ok");
  }
}
