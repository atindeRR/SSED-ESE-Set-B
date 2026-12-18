package edu.lab.food;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Enabled only temporarily for the required controlled latency demonstration. */
@RestController
@ConditionalOnProperty(name = "demo.slow.enabled", havingValue = "true")
class SlowDemoController {
  @GetMapping("/api/demo/slow")
  Map<String, String> slow() throws InterruptedException {
    Thread.sleep(1500);
    return Map.of("status", "demo completed");
  }
}
