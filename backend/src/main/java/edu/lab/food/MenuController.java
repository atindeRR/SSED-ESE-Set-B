package edu.lab.food;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
    private final JdbcTemplate database;
    private final ObjectMapper json;
    private final List<Map<String, Object>> menu = List.of(
        Map.of("id", 1, "name", "Margherita Pizza", "price", 249),
        Map.of("id", 2, "name", "Veg Burger", "price", 129),
        Map.of("id", 3, "name", "Pasta Alfredo", "price", 199)
    );

    public MenuController(JdbcTemplate database, ObjectMapper json) {
        this.database = database;
        this.json = json;
    }

    @GetMapping("/menu")
    public List<Map<String, Object>> menu() {
        return menu;
    }

    public record OrderRequest(List<Map<String, Object>> items) {}

    @PostMapping("/orders")
    public Map<String, Object> order(@RequestBody OrderRequest request) throws JsonProcessingException {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one item");
        }
        String id = "FOOD-" + UUID.randomUUID();
        database.update("INSERT INTO food_orders (order_id, items) VALUES (?, ?)",
            id, json.writeValueAsString(request.items()));
        return Map.of("message", "Demo order received", "orderId", id, "items", request.items());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}

@RestController
class HealthController {
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
