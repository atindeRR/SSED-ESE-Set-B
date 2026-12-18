package edu.lab.food;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Enabled only during the controlled alert test. Never routed by the frontend.
@Profile("monitor-test")
@RestController
class MonitoringTestController {
    @GetMapping("/test/slow")
    Map<String,String> delayed() throws InterruptedException {
        Thread.sleep(1500);
        return Map.of("test", "slow");
    }

    @GetMapping("/test/error")
    ResponseEntity<Void> unavailable() {
        return ResponseEntity.status(503).build();
    }
}
