package edu.lab.food;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Opt-in, in-cluster test traffic only. Nginx blocks this path.
@RestController
@ConditionalOnProperty(name = "demo.probes", havingValue = "true")
class ProbeController {
    @GetMapping("/internal/slow")
    String slow() throws InterruptedException {
        Thread.sleep(1600);
        return "latency sample";
    }

    @GetMapping("/internal/error")
    ResponseEntity<String> error() {
        return ResponseEntity.status(503).body("controlled failure");
    }
}
