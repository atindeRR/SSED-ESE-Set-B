package edu.lab.food;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")

public class MenuController {
  private final JdbcTemplate db;
  private final ObjectMapper mapper;
  public MenuController(JdbcTemplate db, ObjectMapper mapper) {
    this.db = db;
    this.mapper = mapper;
  }
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  @GetMapping("/menu") public List<Map<String,Object>> menu() { return menu; }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) throws com.fasterxml.jackson.core.JsonProcessingException {
    String id = "FOOD-" + UUID.randomUUID();
    db.update("INSERT INTO orders(id, items) VALUES (?, ?)", id,
        mapper.writeValueAsString(body.getOrDefault("items", List.of())));
    return Map.of("message","Demo order received","orderId",id,"items",body.getOrDefault("items",List.of()));
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
@ConditionalOnProperty(name="demo.slow", havingValue="true")
class LatencyTest {
  @GetMapping("/test/slow")
  public String slow() throws InterruptedException {
    Thread.sleep(1500);
    return "controlled latency";
  }
}
