package edu.lab.food;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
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
  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
  ));

  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @PostConstruct
  public void initDb() {
    try {
      jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS food_orders (" +
        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
        "order_code VARCHAR(64) NOT NULL, " +
        "items_json TEXT NOT NULL, " +
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
      );
    } catch (Exception ex) {
      log.warn("Could not initialize food_orders table on startup (will retry on order): {}", ex.getMessage());
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(required = false, defaultValue = "0") long delayMs)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(
      @RequestBody Map<String, Object> body,
      @RequestParam(required = false, defaultValue = "0") long delayMs) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 10000));
    }
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    try {
      jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS food_orders (" +
        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
        "order_code VARCHAR(64) NOT NULL, " +
        "items_json TEXT NOT NULL, " +
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
      );
      jdbcTemplate.update(
        "INSERT INTO food_orders (order_code, items_json) VALUES (?, ?)",
        orderId,
        String.valueOf(items)
      );
    } catch (Exception ex) {
      log.warn("Order DB persistence skipped: {}", ex.getMessage());
    }
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() {
    return jdbcTemplate.queryForList("SELECT id, order_code, items_json, created_at FROM food_orders ORDER BY id DESC LIMIT 20");
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  @GetMapping("/simulate-error")
  public ResponseEntity<Map<String, String>> simulateError() {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
      .body(Map.of("error", "Simulated 500 error for Prometheus/Grafana verification"));
  }
}

@RestController
class HealthController {
  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
