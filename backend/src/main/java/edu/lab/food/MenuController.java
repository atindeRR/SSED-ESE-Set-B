package edu.lab.food;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.fasterxml.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api")
public class MenuController {
  private final JdbcTemplate db;
  public MenuController(JdbcTemplate db) { this.db = db; }

  @GetMapping("/menu")
  public List<Map<String,Object>> menu() {
    return List.of(Map.of("id",1,"name","Margherita Pizza","price",249),
                   Map.of("id",2,"name","Veg Burger","price",129),
                   Map.of("id",3,"name","Pasta Alfredo","price",199));
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody JsonNode body) {
    JsonNode items = body.path("items");
    if (!items.isArray() || items.isEmpty() || items.size()>25)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO demo_orders(order_id,items) VALUES (?,?)", id, items.toString());
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }

  @GetMapping("/health")
  public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  private final JdbcTemplate db;
  HealthController(JdbcTemplate db) { this.db=db; }

  @GetMapping("/health")
  public Map<String,String> health() {
    db.queryForObject("SELECT 1",Integer.class);
    return Map.of("status","ok","mysql","up");
  }
}

// Only enabled on the disposable verification cluster. No Nginx route.
@RestController
@ConditionalOnProperty(name="demo.enabled", havingValue="true")
class MonitoringTest {
  @GetMapping("/demo/slow")
  public String slow() throws InterruptedException { Thread.sleep(1600); return "ok"; }
  @GetMapping("/demo/error")
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public String error() { return "controlled test"; }
}
