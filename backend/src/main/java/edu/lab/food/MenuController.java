package edu.lab.food;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
@SuppressWarnings("rawtypes")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;

  public record MenuItem(int id, String name, int price) {}

  private final MenuItem[] menu = new MenuItem[] {
    new MenuItem(1, "Margherita Pizza", 249),
    new MenuItem(2, "Veg Burger", 129),
    new MenuItem(3, "Pasta Alfredo", 199)
  };

  @Autowired
  public MenuController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping("/menu")
  public MenuItem[] menu() {
    return menu;
  }

  @PostMapping("/orders")
  public Map order(@RequestBody Map body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = (body != null && body.get("items") != null) ? body.get("items") : List.of();
    boolean persisted = false;
    try {
      jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS demo_orders (id VARCHAR(64) PRIMARY KEY, payload TEXT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
      );
      jdbcTemplate.update("INSERT INTO demo_orders (id, payload) VALUES (?, ?)", orderId, String.valueOf(items));
      persisted = true;
    } catch (Exception ignored) {
    }
    return Map.of(
      "message", "Demo order received",
      "orderId", orderId,
      "items", items,
      "persistedToMysql", persisted
    );
  }

  @GetMapping("/slow")
  public Map slow(@RequestParam(defaultValue = "1500") long delayMs) throws InterruptedException {
    long clamped = Math.max(0, Math.min(delayMs, 5000));
    Thread.sleep(clamped);
    return Map.of("status", "delayed", "delayMs", clamped);
  }

  @GetMapping("/error")
  public Map triggerError() {
    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated 500 error for monitoring");
  }

  @GetMapping("/health")
  public Map health() {
    return Map.of("status", "ok");
  }
}

@RestController
@SuppressWarnings("rawtypes")
class HealthController {
  @GetMapping("/health")
  public Map health() {
    return Map.of("status", "ok");
  }
}
