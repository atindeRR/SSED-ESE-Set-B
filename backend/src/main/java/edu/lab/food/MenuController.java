package edu.lab.food;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for the Online Food Ordering System.
 *
 * The menu and the demo orders are stored in MySQL, which is provisioned from
 * src/main/resources/schema.sql, so the Kubernetes MySQL Pod must be reachable
 * before this backend reports healthy.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private final JdbcTemplate jdbc;

  public MenuController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu() {
    return jdbc.query(
        "SELECT id, name, price FROM menu ORDER BY id",
        (rs, rowNum) -> {
          Map<String, Object> item = new LinkedHashMap<>();
          item.put("id", rs.getLong("id"));
          item.put("name", rs.getString("name"));
          item.put("price", rs.getBigDecimal("price"));
          return item;
        });
  }

  @PostMapping("/orders")
  public Map<String, Object> order(@RequestBody Map<String, Object> body) {
    String orderId = "FOOD-" + System.currentTimeMillis();
    String items = String.valueOf(body.getOrDefault("items", List.of()));
    jdbc.update("INSERT INTO orders (order_id, items) VALUES (?, ?)", orderId, items);
    return Map.of(
        "message", "Demo order received and stored in MySQL",
        "orderId", orderId,
        "items", body.getOrDefault("items", List.of()));
  }
}
