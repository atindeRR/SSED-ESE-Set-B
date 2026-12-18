package edu.lab.food;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate db;
  private final ObjectMapper json;

  public MenuController(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) throws com.fasterxml.jackson.core.JsonProcessingException {
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO food_orders(id,payload) VALUES (?,?)", id, json.writeValueAsString(body));
    return Map.of("message","Demo order received","orderId",id,"items",body.getOrDefault("items",List.of()));
  }
  @GetMapping("/health") public Map<String,String> health() { db.queryForObject("SELECT 1", Integer.class); return Map.of("status","ok"); }
}

@RestController
class HealthController {
  private final JdbcTemplate db;
  HealthController(JdbcTemplate db) { this.db = db; }
  @GetMapping("/health") public Map<String,String> health() { db.queryForObject("SELECT 1", Integer.class); return Map.of("status","ok"); }
}

