package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  private final JdbcTemplate jdbc;
  private final ObjectMapper json;
  public MenuController(JdbcTemplate jdbc, ObjectMapper json) { this.jdbc = jdbc; this.json = json; }

  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }

  // Orders are persisted in MySQL (table from schema.sql) so the PVC holds real data.
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) throws JsonProcessingException {
    String orderId = "FOOD-" + System.currentTimeMillis();
    Object items = body.getOrDefault("items", List.of());
    jdbc.update("INSERT INTO orders(order_id, items) VALUES (?, ?)", orderId, json.writeValueAsString(items));
    return Map.of("message","Demo order received","orderId",orderId,"items",items);
  }
  @GetMapping("/orders") public List<Map<String,Object>> orders() {
    return jdbc.queryForList("SELECT order_id, items, created_at FROM orders ORDER BY id DESC LIMIT 20");
  }

  // Controlled test condition for the latency / 5xx alert demo, e.g. /api/simulate?delayMs=1500 or ?status=500
  @GetMapping("/simulate") public ResponseEntity<Map<String,Object>> simulate(
      @RequestParam(defaultValue = "0") long delayMs, @RequestParam(defaultValue = "200") int status) throws InterruptedException {
    long delay = Math.max(0, Math.min(delayMs, 10_000));
    if (status < 200 || status > 599) status = 400;
    Thread.sleep(delay);
    return ResponseEntity.status(status).body(Map.of("delayMs", delay, "status", status));
  }

  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
