package edu.lab.food;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final List<Map<String, Object>> menu = List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
      Map.of("id", 2, "name", "Veg Burger", "price", 129),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199));
  private final long demoDelayMillis;

  MenuController(@Value("${food.demo.menu-delay-ms:0}") long demoDelayMillis) {
    this.demoDelayMillis = demoDelayMillis;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() throws InterruptedException {
    if (demoDelayMillis > 0) {
      Thread.sleep(demoDelayMillis);
    }
    return menu;
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    return Map.of("message", "Demo order received", "orderId",
        "FOOD-" + System.currentTimeMillis(), "items", body.getOrDefault("items", List.of()));
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
