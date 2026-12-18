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
  @GetMapping("/menu") public List<Map<String,Object>> menu() throws InterruptedException {
    // Controlled lab latency. Only accessible via container exec.
    if (java.nio.file.Files.exists(java.nio.file.Path.of("/tmp/setb-delay"))) Thread.sleep(1500);
    return menu;
  }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    String id = "FOOD-"+UUID.randomUUID();
    db.update("INSERT INTO demo_orders(id,items) VALUES (?,?)", id, body.getOrDefault("items",List.of()).toString());
    return Map.of("message","Demo order received","orderId",id,"items",body.getOrDefault("items",List.of()));
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
