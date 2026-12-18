package edu.lab.food;

import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Temporary controlled traffic for the examination alert demonstration. */
@RestController
@ConditionalOnProperty(name = "demo.monitoring.enabled", havingValue = "true")
class MonitoringTestController {
    @GetMapping("/api/demo/slow")
    Map<String, Object> slow(@RequestParam(defaultValue = "1500") int delayMs)
            throws InterruptedException {
        int boundedDelay = Math.max(0, Math.min(delayMs, 3000));
        Thread.sleep(boundedDelay);
        return Map.of("delayMs", boundedDelay, "message", "Controlled latency test");
    }

    @GetMapping("/api/demo/error")
    void error() {
        throw new IllegalStateException("Controlled monitoring test");
    }
}
