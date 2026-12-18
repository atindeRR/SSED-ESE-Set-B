package edu.lab.food;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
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

  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));

  @GetMapping("/menu")
  public List<Map<String,Object>> menu() {
    return menu;
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + System.currentTimeMillis();
    try {
      String itemsJson = objectMapper.writeValueAsString(items);
      jdbcTemplate.update(
        "INSERT INTO demo_orders (order_id, items_json) VALUES (?, ?)",
        orderId, itemsJson
      );
    } catch (Exception e) {
      throw new RuntimeException("Failed to persist demo order", e);
    }
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/health")
  public Map<String,String> health() {
    return Map.of("status","ok");
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String,String> health() {
    return Map.of("status","ok");
  }
}
