package edu.lab.food;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MenuController {
    record Item(int id, String name, int price) {}
    record Order(List<Item> items) {}

    private final List<Item> menu = List.of(
        new Item(1, "Margherita Pizza", 249),
        new Item(2, "Veg Burger", 129),
        new Item(3, "Pasta Alfredo", 199)
    );
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public MenuController(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @GetMapping("/menu")
    public List<Item> menu() { return menu; }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> order(@RequestBody Order order) throws JsonProcessingException {
        if (order.items() == null || order.items().isEmpty() || order.items().size() > 30
                || order.items().stream().anyMatch(item -> item == null || !menu.contains(item))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select valid menu items");
        }
        String id = "FOOD-" + UUID.randomUUID();
        jdbc.update("INSERT INTO demo_orders (order_id, items) VALUES (?, ?)",
            id, json.writeValueAsString(order.items()));
        return Map.of("message", "Demo order received", "orderId", id, "items", order.items());
    }
}

@RestController
class HealthController {
    @GetMapping({"/health", "/api/health"})
    public Map<String, String> health() { return Map.of("status", "ok"); }
}
