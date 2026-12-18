package edu.lab.food.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MenuRepository {

    private final JdbcTemplate jdbcTemplate;

    public MenuRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> findAll() {
        return jdbcTemplate.query(
            "SELECT id, name, price FROM menu_items ORDER BY id",
            (rs, rowNum) -> Map.of(
                "id", rs.getLong("id"),
                "name", rs.getString("name"),
                "price", rs.getInt("price")
            )
        );
    }

    public Optional<Map<String, Object>> findById(long id) {
        List<Map<String, Object>> rows = jdbcTemplate.query(
            "SELECT id, name, price FROM menu_items WHERE id = ?",
            (rs, rowNum) -> Map.of(
                "id", rs.getLong("id"),
                "name", rs.getString("name"),
                "price", rs.getInt("price")
            ),
            id
        );
        return rows.stream().findFirst();
    }

    public boolean existsById(long id) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM menu_items WHERE id = ?",
            Integer.class,
            id
        );
        return count != null && count > 0;
    }

    public void insertSeedItem(long id, String name, int price) {
        jdbcTemplate.update(
            "INSERT INTO menu_items (id, name, price) VALUES (?, ?, ?)",
            id,
            name,
            price
        );
    }
}
