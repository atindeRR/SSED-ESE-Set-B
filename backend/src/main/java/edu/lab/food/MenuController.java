package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String, Object>> menu = List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199));
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final HealthController healthController;
  private final boolean demoDelayEnabled;

  public MenuController(JdbcTemplate jdbc, ObjectMapper mapper, HealthController healthController,
      @Value("${lab.demo-delay.enabled:false}") boolean demoDelayEnabled) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.healthController = healthController;
    this.demoDelayEnabled = demoDelayEnabled;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (demoDelayEnabled && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 2500));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body)
      throws JsonProcessingException {
    Object items = body.getOrDefault("items", List.of());
    String orderId = "FOOD-" + UUID.randomUUID();
    jdbc.update("INSERT INTO food_orders (order_id, items_json) VALUES (?, ?)",
        orderId, mapper.writeValueAsString(items));
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return healthController.health();
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbc;

  HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      jdbc.queryForObject("SELECT 1", Integer.class);
      return ResponseEntity.ok(Map.of("status", "ok", "mysql", "ok"));
    } catch (DataAccessException error) {
      return ResponseEntity.status(503).body(Map.of("status", "unavailable", "mysql", "down"));
    }
  }
}
