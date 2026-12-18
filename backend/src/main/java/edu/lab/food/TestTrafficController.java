package edu.lab.food;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

/**
 * Controlled test endpoints used only for the monitoring demo (Q2):
 *   /api/slow -> sleeps 1.5s so p95 latency goes above 1s and the Grafana alert fires
 *   /api/fail -> returns HTTP 500 so the 5xx panel has data
 */
@RestController
@RequestMapping("/api")
public class TestTrafficController {

  @GetMapping("/slow")
  public Map<String, Object> slow(@RequestParam(defaultValue = "1500") long ms) throws InterruptedException {
    long sleep = Math.min(ms, 5000);
    Thread.sleep(sleep);
    return Map.of("sleptMs", sleep);
  }

  @GetMapping("/fail")
  public Map<String, Object> fail() {
    throw new RuntimeException("Simulated server error for 5xx monitoring demo");
  }
}
