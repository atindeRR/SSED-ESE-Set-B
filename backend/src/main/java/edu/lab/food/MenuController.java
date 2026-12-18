package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));

  @GetMapping("/menu")
  public List<Map<String,Object>> menu(@RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs) throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    if (Boolean.TRUE.equals(body.get("simulateError"))) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated server error");
    }
    return Map.of("message","Demo order received","orderId","FOOD-"+System.currentTimeMillis(),"items",body.getOrDefault("items",List.of()));
  }

  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
