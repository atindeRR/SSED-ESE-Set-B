package edu.lab.food;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String,Object>> menu = new CopyOnWriteArrayList<>(List.of(
    Map.of("id",1,"name","Margherita Pizza","price",249),
    Map.of("id",2,"name","Veg Burger","price",129),
    Map.of("id",3,"name","Pasta Alfredo","price",199)));
  /*
   * Optional X-Delay-Ms request header sleeps before answering. It defaults to 0
   * (no delay) and exists only so that the monitoring alert can be demonstrated
   * with a controlled, reproducible latency condition (capped at 5 seconds).
   */
  @GetMapping("/menu") public List<Map<String,Object>> menu(
      @RequestHeader(value="X-Delay-Ms", defaultValue="0") long delayMs) throws InterruptedException {
    if (delayMs > 0) Thread.sleep(Math.min(delayMs, 5000));
    return menu;
  }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    return Map.of("message","Demo order received","orderId","FOOD-"+System.currentTimeMillis(),"items",body.getOrDefault("items",List.of()));
  }
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}

@RestController
class HealthController {
  @GetMapping("/health") public Map<String,String> health() { return Map.of("status","ok"); }
}
