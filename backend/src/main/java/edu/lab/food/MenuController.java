package edu.lab.food;

import java.util.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
public class MenuController {
  private final List<Map<String,Object>> menu = List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199));
  private final JdbcTemplate db;
  private final ObjectMapper mapper;
  private final boolean loadTestEnabled;
  public MenuController(JdbcTemplate db, ObjectMapper mapper,
      @Value("${lab.load-test.enabled:false}") boolean loadTestEnabled) {
    this.db = db; this.mapper = mapper; this.loadTestEnabled = loadTestEnabled;
  }
  @GetMapping("/menu")
  public List<Map<String,Object>> menu(@RequestParam(defaultValue="0") int delayMs) throws InterruptedException {
    if (delayMs != 0) {
      if (!loadTestEnabled || delayMs < 0 || delayMs > 3000)
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Test delay disabled or invalid");
      Thread.sleep(delayMs);
    }
    return menu;
  }
  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Map<String,Object> body) throws JsonProcessingException {
    if (!(body.get("items") instanceof List<?> items) || items.isEmpty() || items.size()>50)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide 1–50 menu items");
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO food_orders (order_id, items_json) VALUES (?, ?)", id, mapper.writeValueAsString(items));
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }
  @GetMapping("/orders/{id}")
  public Map<String,Object> getOrder(@PathVariable String id) throws JsonProcessingException {
    var rows = db.queryForList("SELECT order_id, items_json FROM food_orders WHERE order_id = ?", id);
    if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    return Map.of("orderId",id,"items",mapper.readTree(rows.get(0).get("items_json").toString()));
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  private final JdbcTemplate db;
  HealthController(JdbcTemplate db) { this.db = db; }
  @GetMapping("/health") public ResponseEntity<Map<String,String>> health() {
    try {
      db.queryForObject("SELECT 1", Integer.class);
      return ResponseEntity.ok(Map.of("status","ok","database","up"));
    } catch (Exception e) {
      return ResponseEntity.status(503).body(Map.of("status","down","database","unavailable"));
    }
  }
}
