package edu.lab.food;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private static final List<Map<String, Object>> MENU = List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199));

  private final JdbcTemplate jdbc;
  private final ObjectMapper json;

  MenuController(JdbcTemplate jdbc, ObjectMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return MENU;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) throws JsonProcessingException {
    Object items = body.get("items");
    if (items == null) {
      items = List.of();
    }
    String orderId = "FOOD-" + UUID.randomUUID();
    jdbc.update("INSERT INTO demo_orders (order_id, items) VALUES (?, ?)", orderId, json.writeValueAsString(items));
    return Map.of("message", "Demo order received", "orderId", orderId, "items", items);
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}

@RestController
class HealthController {
  private final HealthEndpoint healthEndpoint;

  HealthController(HealthEndpoint healthEndpoint) {
    this.healthEndpoint = healthEndpoint;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health(@RequestParam(defaultValue = "false") boolean readiness) {
    if (readiness && !Status.UP.equals(healthEndpoint.healthForPath("readiness").getStatus())) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "unavailable"));
    }
    return ResponseEntity.ok(Map.of("status", "ok"));
  }
}
