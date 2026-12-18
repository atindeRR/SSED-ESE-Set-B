package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing food menu, order persistence, health, and controlled test endpoints.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {

  private static final Logger log = LoggerFactory.getLogger(MenuController.class);
  private static final List<Map<String, Object>> DEFAULT_MENU = List.of(
      Map.of("id", 1, "name", "Margherita Pizza", "price", 249, "category", "Pizza"),
      Map.of("id", 2, "name", "Veg Burger", "price", 129, "category", "Burgers"),
      Map.of("id", 3, "name", "Pasta Alfredo", "price", 199, "category", "Pasta"),
      Map.of("id", 4, "name", "Paneer Tikka Roll", "price", 159, "category", "Wraps"),
      Map.of("id", 5, "name", "Cold Coffee", "price", 99, "category", "Beverages"));

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final List<Map<String, Object>> fallbackOrders = new CopyOnWriteArrayList<>();
  private volatile boolean dbInitialized = false;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void init() {
    ensureSchema();
  }

  private synchronized boolean ensureSchema() {
    if (dbInitialized) {
      return true;
    }
    try {
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS menu_items ("
              + "id INT PRIMARY KEY AUTO_INCREMENT, "
              + "name VARCHAR(120) NOT NULL, "
              + "price INT NOT NULL, "
              + "category VARCHAR(60) NOT NULL DEFAULT 'Main'"
              + ")");
      jdbcTemplate.execute(
          "CREATE TABLE IF NOT EXISTS orders ("
              + "id BIGINT PRIMARY KEY AUTO_INCREMENT, "
              + "order_id VARCHAR(64) NOT NULL UNIQUE, "
              + "customer_name VARCHAR(120) NOT NULL DEFAULT 'Campus Customer', "
              + "items_json TEXT NOT NULL, "
              + "total_amount INT NOT NULL DEFAULT 0, "
              + "status VARCHAR(32) NOT NULL DEFAULT 'CONFIRMED', "
              + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
              + ")");

      Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
      if (count != null && count == 0) {
        for (Map<String, Object> item : DEFAULT_MENU) {
          jdbcTemplate.update(
              "INSERT INTO menu_items (id, name, price, category) VALUES (?, ?, ?, ?)",
              item.get("id"), item.get("name"), item.get("price"), item.get("category"));
        }
      }
      dbInitialized = true;
      log.info("MySQL schema initialized and menu seeded.");
      return true;
    } catch (Exception ex) {
      log.warn("MySQL schema initialization deferred: {}", ex.getMessage());
      return false;
    }
  }

  /**
   * Returns the food menu. Supports optional delayMs and fail query parameters for controlled
   * monitoring and alerting tests without modifying normal traffic behavior.
   */
  @GetMapping("/menu")
  public ResponseEntity<?> menu(
      @RequestParam(name = "delayMs", required = false, defaultValue = "0") long delayMs,
      @RequestParam(name = "fail", required = false, defaultValue = "false") boolean fail)
      throws InterruptedException {
    if (delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 15000));
    }
    if (fail) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("error", "Simulated 500 error for monitoring verification", "status", 500));
    }
    if (ensureSchema()) {
      List<Map<String, Object>> rows = jdbcTemplate.query(
          "SELECT id, name, price, category FROM menu_items ORDER BY id ASC",
          (rs, rowNum) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("name", rs.getString("name"));
            m.put("price", rs.getInt("price"));
            m.put("category", rs.getString("category"));
            return m;
          });
      return ResponseEntity.ok(rows);
    }
    return ResponseEntity.ok(DEFAULT_MENU);
  }

  /** Returns recent orders persisted in MySQL. */
  @GetMapping("/orders")
  public ResponseEntity<List<Map<String, Object>>> listOrders() {
    if (ensureSchema()) {
      List<Map<String, Object>> rows = jdbcTemplate.query(
          "SELECT order_id, customer_name, items_json, total_amount, status, created_at "
              + "FROM orders ORDER BY id DESC LIMIT 25",
          (rs, rowNum) -> {
            Map<String, Object> order = new LinkedHashMap<>();
            order.put("orderId", rs.getString("order_id"));
            order.put("customerName", rs.getString("customer_name"));
            order.put("totalAmount", rs.getInt("total_amount"));
            order.put("status", rs.getString("status"));
            Timestamp ts = rs.getTimestamp("created_at");
            order.put("createdAt", ts != null ? ts.toInstant().toString() : Instant.now().toString());
            try {
              List<Map<String, Object>> parsed = objectMapper.readValue(
                  rs.getString("items_json"), new TypeReference<List<Map<String, Object>>>() {});
              order.put("items", parsed);
            } catch (Exception e) {
              order.put("items", List.of());
            }
            return order;
          });
      return ResponseEntity.ok(rows);
    }
    return ResponseEntity.ok(fallbackOrders);
  }

  /** Submits a new food order and persists it in MySQL. */
  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody(required = false) Map<String, Object> body) {
    if (body == null) {
      return ResponseEntity.badRequest().body(Map.of("error", "Request body is required"));
    }
    Object rawItems = body.getOrDefault("items", List.of());
    if (!(rawItems instanceof List<?> itemList) || itemList.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("error", "At least one menu item is required"));
    }

    int total = 0;
    List<Map<String, Object>> normalizedItems = new ArrayList<>();
    for (Object obj : itemList) {
      if (obj instanceof Map<?, ?> mapObj) {
        Map<String, Object> entry = new LinkedHashMap<>();
        Object idVal = mapObj.get("id");
        Object nameVal = mapObj.get("name");
        int price = mapObj.get("price") instanceof Number n ? n.intValue() : 0;
        int qty = mapObj.get("quantity") instanceof Number q ? Math.max(1, q.intValue()) : 1;
        entry.put("id", idVal);
        entry.put("name", nameVal != null ? nameVal.toString() : "Item");
        entry.put("price", price);
        entry.put("quantity", qty);
        total += price * qty;
        normalizedItems.add(entry);
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    String customerName = body.get("customerName") != null
        ? body.get("customerName").toString()
        : "Campus Customer";

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("message", "Demo order received");
    response.put("orderId", orderId);
    response.put("customerName", customerName);
    response.put("totalAmount", total);
    response.put("items", normalizedItems);
    response.put("createdAt", Instant.now().toString());

    if (ensureSchema()) {
      try {
        String itemsJson = objectMapper.writeValueAsString(normalizedItems);
        jdbcTemplate.update(
            "INSERT INTO orders (order_id, customer_name, items_json, total_amount, status) "
                + "VALUES (?, ?, ?, ?, ?)",
            orderId, customerName, itemsJson, total, "CONFIRMED");
        response.put("storage", "mysql");
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
      } catch (Exception ex) {
        log.error("Failed to persist order in MySQL: {}", ex.getMessage());
      }
    }

    response.put("storage", "memory-fallback");
    fallbackOrders.add(0, response);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /** Controlled error endpoint for HTTP 5xx metric verification. */
  @GetMapping("/error-test")
  public ResponseEntity<Map<String, Object>> errorTest() {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("error", "Controlled 500 Internal Server Error", "status", 500));
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, Object>> health() {
    return HealthController.checkHealth(jdbcTemplate);
  }
}

@RestController
class HealthController {

  private final JdbcTemplate jdbcTemplate;

  HealthController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  static ResponseEntity<Map<String, Object>> checkHealth(JdbcTemplate jdbcTemplate) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("status", "ok");
    try {
      Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      body.put("database", (one != null && one == 1) ? "connected" : "unknown");
      return ResponseEntity.ok(body);
    } catch (Exception ex) {
      body.put("status", "degraded");
      body.put("database", "disconnected");
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, Object>> health() {
    return checkHealth(jdbcTemplate);
  }
}
