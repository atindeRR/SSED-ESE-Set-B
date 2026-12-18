package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final org.springframework.jdbc.core.JdbcTemplate db;
  private final com.fasterxml.jackson.databind.ObjectMapper json;
  MenuController(org.springframework.jdbc.core.JdbcTemplate db, com.fasterxml.jackson.databind.ObjectMapper json) {
    this.db = db;
    this.json = json;
  }
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) throws java.io.IOException {
    String id = "FOOD-" + UUID.randomUUID();
    Object items = body.getOrDefault("items",List.of());
    db.update("INSERT INTO orders(id,items) VALUES (?,?)",id,json.writeValueAsString(items));
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
@org.springframework.context.annotation.Profile("lab")
class LoadController {
  @GetMapping("/lab/slow") public String slow() throws InterruptedException {
    Thread.sleep(1600);
    return "ok";
  }
  @GetMapping("/lab/error") @ResponseStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
  public String error() { return "controlled error"; }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
