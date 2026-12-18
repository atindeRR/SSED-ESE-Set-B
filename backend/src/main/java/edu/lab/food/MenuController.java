package edu.lab.food;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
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
  private final ObjectMapper json;

  public MenuController(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  public record Item(int id) {}
  public record Order(List<Item> items) {}

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Order body) throws JsonProcessingException {
    if (body.items() == null || body.items().isEmpty() || body.items().size() > 50)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select 1 to 50 items");
    List<Map<String,Object>> items = new ArrayList<>();
    for (Item item : body.items()) {
      items.add(menu.stream().filter(row -> item != null && row.get("id").equals(item.id()))
        .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown item")));
    }
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO demo_orders(id,items) VALUES (?,?)", id, json.writeValueAsString(items));
    return Map.of("message","Demo order received","orderId",id,"items",items);
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
