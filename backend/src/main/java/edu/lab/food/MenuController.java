package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final org.springframework.jdbc.core.JdbcTemplate db;
  public MenuController(org.springframework.jdbc.core.JdbcTemplate db) { this.db = db; }
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    if (!(body.get("items") instanceof List<?> items) || items.isEmpty())
      throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO demo_orders(id, items) VALUES (?, ?)", id,
        new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(items).toString());
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
