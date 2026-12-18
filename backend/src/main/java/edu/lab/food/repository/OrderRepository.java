package edu.lab.food.repository;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {

    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long insertOrder(String orderCode, int totalAmount) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO orders (order_code, total_amount) VALUES (?, ?)",
                new String[]{"id"}
            );
            ps.setString(1, orderCode);
            ps.setInt(2, totalAmount);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to retrieve generated order ID");
        }
        return key.longValue();
    }

    public void insertOrderItem(long orderId, long menuItemId, String itemName, int quantity, int unitPrice) {
        jdbcTemplate.update(
            "INSERT INTO order_items (order_id, menu_item_id, item_name, quantity, unit_price) VALUES (?, ?, ?, ?, ?)",
            orderId,
            menuItemId,
            itemName,
            quantity,
            unitPrice
        );
    }

    public Optional<Map<String, Object>> findOrderByCode(String orderCode) {
        List<Map<String, Object>> rows = jdbcTemplate.query(
            "SELECT id, order_code, total_amount, created_at FROM orders WHERE order_code = ?",
            (rs, rowNum) -> Map.of(
                "id", rs.getLong("id"),
                "orderCode", rs.getString("order_code"),
                "totalAmount", rs.getInt("total_amount"),
                "createdAt", rs.getTimestamp("created_at").toString()
            ),
            orderCode
        );
        return rows.stream().findFirst();
    }

    public List<Map<String, Object>> findOrderItems(long orderId) {
        return jdbcTemplate.query(
            "SELECT id, order_id, menu_item_id, item_name, quantity, unit_price FROM order_items WHERE order_id = ? ORDER BY id",
            (rs, rowNum) -> Map.of(
                "id", rs.getLong("id"),
                "orderId", rs.getLong("order_id"),
                "menuItemId", rs.getLong("menu_item_id"),
                "itemName", rs.getString("item_name"),
                "quantity", rs.getInt("quantity"),
                "unitPrice", rs.getInt("unit_price")
            ),
            orderId
        );
    }
}
