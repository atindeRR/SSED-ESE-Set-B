package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController


public class MenuController {
  private final org.springframework.jdbc.core.JdbcTemplate db;
  public MenuController(org.springframework.jdbc.core.JdbcTemplate db) { this.db = db; }

  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  @GetMapping("/api/menu") public List<Map<String,Object>> menu() { return menu; }
  @PostMapping("/api/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO orders (id, payload) VALUES (?, ?)", id, new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(body).toString());
    return Map.of("message","Demo order received","orderId",id,"items",body.getOrDefault("items",List.of()));
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

