package edu.lab.food;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

/** Exam support endpoints: prove MySQL connectivity and create a controlled latency condition. */
@RestController
@RequestMapping("/api")
class DiagnosticsController {
  private final JdbcTemplate jdbc;
  DiagnosticsController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  /** Runs SELECT 1 against MySQL through the configured datasource (Service DNS). Not used by probes. */
  @GetMapping("/db-check")
  public ResponseEntity<Map<String,Object>> dbCheck() {
    try {
      Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
      String db = jdbc.queryForObject("SELECT DATABASE()", String.class);
      return ResponseEntity.ok(Map.of("database", "UP", "select1", one, "schema", String.valueOf(db)));
    } catch (Exception e) {
      return ResponseEntity.status(503).body(Map.of("database", "DOWN", "error", String.valueOf(e.getMessage())));
    }
  }

  /** Demo only: sleeps for ms (capped at 5000) so the p95 latency alert can be demonstrated. */
  @GetMapping("/slow")
  public Map<String,Object> slow(@RequestParam(defaultValue = "1500") long ms) throws InterruptedException {
    long d = Math.max(0, Math.min(ms, 5000));
    Thread.sleep(d);
    return Map.of("sleptMs", d);
  }
}
