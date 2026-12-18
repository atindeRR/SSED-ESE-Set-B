package edu.lab.food;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HealthController {
  private final JdbcTemplate jdbc;

  HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  ResponseEntity<Map<String, String>> health(
      @RequestParam(defaultValue = "false") boolean readiness) {
    if (readiness) {
      try {
        jdbc.queryForObject("SELECT 1", Integer.class);
      } catch (DataAccessException exception) {
        return ResponseEntity.status(503).body(Map.of("status", "database unavailable"));
      }
    }
    return ResponseEntity.ok(Map.of("status", "ok"));
  }
}
