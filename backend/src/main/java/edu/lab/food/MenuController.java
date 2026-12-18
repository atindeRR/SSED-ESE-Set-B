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
  @GetMapping("/menu") public List<Map<String,Object>> menu(
      @RequestParam(defaultValue = "0") long delayMs) {
    long boundedDelayMs = Math.max(0, Math.min(delayMs, 10_000));
    if (boundedDelayMs > 0) {
      try {
        Thread.sleep(boundedDelayMs);
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
      }
    }
    return menu;
  }
  @PostMapping("/orders") public Map<String,Object> order(@RequestBody Map<String,Object> body) {
    return Map.of("message","Demo order received","orderId","FOOD-"+System.currentTimeMillis(),"items",body.getOrDefault("items",List.of()));
  }
}
