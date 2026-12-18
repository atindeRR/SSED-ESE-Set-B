package edu.lab.food;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class TestController {
  @GetMapping("/slow")
  public Map<String,String> slow(@RequestParam(defaultValue = "1500") long ms) throws InterruptedException {
    Thread.sleep(ms);
    return Map.of("status", "slow", "delayMs", String.valueOf(ms));
  }

  @GetMapping("/error")
  public ResponseEntity<Map<String,String>> error() {
    return ResponseEntity.status(500).body(Map.of("status", "simulated server error"));
  }
}
