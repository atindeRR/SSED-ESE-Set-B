package edu.lab.food;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MenuController {
    private final JdbcTemplate db;

    public MenuController(JdbcTemplate db) {
        this.db = db;
    }

    public record Item(int id) {}
    public record OrderRequest(List<Item> items) {}

    @GetMapping("/menu")
    public List<Map<String,Object>> menu() {
        return db.queryForList("SELECT id, name, price FROM menu ORDER BY id");
    }

    @Transactional
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> order(@RequestBody OrderRequest body) {
        if (body.items() == null || body.items().isEmpty() || body.items().size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String id = "FOOD-" + UUID.randomUUID();
        db.update("INSERT INTO food_orders(order_id) VALUES (?)", id);
        for (Item item : body.items()) {
            if (item == null || db.update("""
                    INSERT INTO order_items(order_id, menu_id, price)
                    SELECT ?, id, price FROM menu WHERE id = ?
                    """, id, item.id()) != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
        }
        return Map.of("message", "Demo order received", "orderId", id, "items", body.items());
    }

    @GetMapping("/orders/{id}")
    public Map<String,Object> findOrder(@PathVariable("id") String id) {
        var items = db.queryForList("""
                SELECT m.id, m.name, i.price FROM order_items i
                JOIN menu m ON m.id=i.menu_id WHERE i.order_id=?
                """, id);
        if (items.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return Map.of("orderId", id, "items", items);
    }
}

@RestController
class HealthController {
    @GetMapping({"/health", "/api/health"})
    public Map<String,String> health() {
        return Map.of("status", "ok");
    }
}
