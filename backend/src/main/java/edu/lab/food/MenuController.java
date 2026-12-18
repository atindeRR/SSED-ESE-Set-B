package edu.lab.food;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));

  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;

  public MenuController(JdbcTemplate jdbc, ObjectMapper mapper) {
    this.jdbc = jdbc;
    this.mapper = mapper;
  }

  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }

  /** Places a demo order and stores it in MySQL (persisted on the PVC). */
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    Object items = body.getOrDefault("items", List.of());
    String orderRef = "FOOD-" + System.currentTimeMillis();
    BigDecimal total = BigDecimal.ZERO;
    if (items instanceof List<?> list) {
      for (Object o : list) {
        if (o instanceof Map<?,?> m && m.get("price") instanceof Number n) total = total.add(new BigDecimal(n.toString()));
      }
    }
    String json;
    try { json = mapper.writeValueAsString(items); }
    catch (JsonProcessingException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid items"); }
    jdbc.update("INSERT INTO orders (order_ref, items_json, total) VALUES (?, ?, ?)", orderRef, json, total);
    return Map.of("message","Demo order received","orderId",orderRef,"total",total,"items",items);
  }

  /** Lists the most recent orders from MySQL (proves persistence across pod restarts). */
  @GetMapping("/orders") public List<Map<String,Object>> orders() {
    return jdbc.queryForList("SELECT id, order_ref AS orderId, total, created_at AS createdAt FROM orders ORDER BY id DESC LIMIT 20");
  }

  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }

  // ---- Controlled test endpoints, used only to demonstrate monitoring and alerting ----

  /** Sleeps for the given milliseconds (max 5000) to simulate a slow API. Used for the p95 latency alert demo. */
  @GetMapping("/test/slow") public Map<String,Object> slow(@RequestParam(defaultValue = "1500") long ms) throws InterruptedException {
    long delay = Math.max(0, Math.min(ms, 5000));
    Thread.sleep(delay);
    return Map.of("status","ok","delayMs",delay);
  }

  /** Always returns HTTP 500. Used to demonstrate the 5xx rate query and panel. */
  @GetMapping("/test/error") public Map<String,Object> error() {
    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated server error");
  }
}

/** Plain liveness/readiness endpoint used by the Kubernetes probes. */
@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
