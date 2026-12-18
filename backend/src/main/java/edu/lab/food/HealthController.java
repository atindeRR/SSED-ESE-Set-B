package edu.lab.food;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Simple health endpoint used by the Kubernetes liveness and readiness probes.
 * It also verifies that the MySQL connection is usable.
 */
@RestController
public class HealthController {

  private final JdbcTemplate jdbc;

  public HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    try {
      jdbc.queryForObject("SELECT 1", Integer.class);
      return Map.of("status", "ok");
    } catch (Exception ex) {
      return Map.of("status", "degraded");
    }
  }
}
