package edu.lab.food;
import java.util.*;
import com.fasterxml.jackson.databind.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")

public class MenuController {
  private final List<Map<String,Object>> menu = List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199));
  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }
  private final JdbcTemplate db;
  public MenuController(JdbcTemplate db) { this.db = db; }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody JsonNode body) {
    JsonNode items = body.path("items");
    if (!items.isArray() || items.isEmpty() || items.size() > 100) throw invalid();
    for (JsonNode item : items) {
      JsonNode id = item.path("id");
      JsonNode qty = item.path("quantity");
      if (!id.isInt() || menu.stream().noneMatch(m -> m.get("id").equals(id.intValue()))
          || (!qty.isMissingNode() && (!qty.isInt() || qty.intValue() < 1 || qty.intValue() > 100)))
        throw invalid();
    }
    String key = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO orders(order_id, items) VALUES (?, ?)", key, items.toString());
    return Map.of("message","Demo order received","orderId",key,"items",items);
  }

  private ResponseStatusException invalid() {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid items");
  }

  @ExceptionHandler(org.springframework.dao.DataAccessException.class)
  @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
  public Map<String,String> unavailable() { return Map.of("message","Order storage unavailable"); }

  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
@ConditionalOnProperty(name="demo.slow", havingValue="true")
class SlowDemoController {
  @GetMapping("/api/demo/slow")
  public String slow() throws InterruptedException {
    Thread.sleep(1750);
    return "demo";
  }
}
