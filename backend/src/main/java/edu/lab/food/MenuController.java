package edu.lab.food;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String,Object>> menu = List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199));
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final boolean delayEnabled;

  public MenuController(JdbcTemplate jdbc, ObjectMapper mapper,
      @Value("${food.demo.delay.enabled}") boolean delayEnabled) {
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.delayEnabled = delayEnabled;
  }

  @GetMapping("/menu")
  public List<Map<String,Object>> menu(@RequestParam(defaultValue="0") int delayMs)
      throws InterruptedException {
    if (delayEnabled && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 3000));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Map<String,Object> body)
      throws JsonProcessingException {
    String id = "FOOD-" + UUID.randomUUID();
    Object items = body.getOrDefault("items", List.of());
    jdbc.update("INSERT INTO orders (id, items) VALUES (?, ?)", id, mapper.writeValueAsString(items));
    return Map.of("message", "Demo order received", "orderId", id, "items", items);
  }

  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
