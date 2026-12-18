package edu.lab.food;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private static final Logger log = LoggerFactory.getLogger(MenuController.class);

  private final List<Map<String, Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
    Map.of("id", 2, "name", "Veg Burger", "price", 129),
    Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
  ));

  @Autowired(required = false)
  private JdbcTemplate jdbcTemplate;

  @PostConstruct
  public void initOrdersTable() {
    if (jdbcTemplate == null) {
      return;
    }
    try {
      jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS demo_orders (" +
        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
        "order_id VARCHAR(64) NOT NULL, " +
        "items_summary VARCHAR(512) NOT NULL, " +
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
      );
    } catch (Exception ex) {
      log.warn("Could not initialize demo_orders table at startup: {}", ex.getMessage());
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs) {
    if (delayMs > 0) {
      long boundedDelay = Math.min(delayMs, 5000L);
      try {
        Thread.sleep(boundedDelay);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());

    if (jdbcTemplate != null) {
      try {
        String summary = String.valueOf(items);
        if (summary.length() > 500) {
          summary = summary.substring(0, 500);
        }
        jdbcTemplate.update(
          "INSERT INTO demo_orders (order_id, items_summary) VALUES (?, ?)",
          orderId,
          summary
        );
      } catch (Exception ex) {
        log.warn("Failed to persist order {} to MySQL: {}", orderId, ex.getMessage());
      }
    }

    return Map.of(
      "message", "Demo order received",
      "orderId", orderId,
      "items", items
    );
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> orders() {
    if (jdbcTemplate == null) {
      return List.of();
    }
    return jdbcTemplate.queryForList(
      "SELECT order_id, items_summary, created_at FROM demo_orders ORDER BY id DESC LIMIT 20"
    );
  }

  @GetMapping("/simulate-error")
  public Map<String, String> simulateError() {
    throw new ResponseStatusException(
      HttpStatus.INTERNAL_SERVER_ERROR,
      "Simulated backend 500 error for monitoring verification"
    );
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
