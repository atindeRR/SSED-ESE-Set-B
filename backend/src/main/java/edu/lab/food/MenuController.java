package edu.lab.food;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MenuController {
  private final JdbcTemplate db;

  public MenuController(JdbcTemplate db) {
    this.db = db;
  }

  @GetMapping("/menu")
  public List<Map<String,Object>> menu() {
    return List.of(
      Map.of("id",1,"name","Margherita Pizza","price",249),
      Map.of("id",2,"name","Veg Burger","price",129),
      Map.of("id",3,"name","Pasta Alfredo","price",199));
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody JsonNode body) {
    JsonNode items = body.path("items");
    if (!items.isArray() || items.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a menu item");
    }
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO demo_orders(id, items) VALUES (?, ?)", id, items.toString());
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }
}

@RestController
class HealthController {
  @GetMapping({"/health", "/api/health"})
  public Map<String,String> health() { return Map.of("status","ok"); }
}
