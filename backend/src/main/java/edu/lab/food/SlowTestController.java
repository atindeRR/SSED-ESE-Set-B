package edu.lab.food;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/test")
@ConditionalOnProperty(name = "app.test.endpoints.enabled", havingValue = "true")
class SlowTestController {
  @GetMapping("/slow")
  public Map<String, String> slowRequest() {
    try {
      Thread.sleep(1200);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "Test request interrupted", exception);
    }
    return Map.of("message", "Controlled slow-request test");
  }
}
