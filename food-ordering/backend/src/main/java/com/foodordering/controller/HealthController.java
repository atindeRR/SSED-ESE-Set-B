package com.foodordering.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    /** Used by Kubernetes liveness/readiness probes. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    /** Controlled test endpoint: simulates a slow request so the latency alert can be demonstrated. */
    @GetMapping("/api/slow")
    public Map<String, Object> slow(@RequestParam(defaultValue = "1500") long ms) throws InterruptedException {
        long capped = Math.min(Math.max(ms, 0), 10000);
        Thread.sleep(capped);
        return Map.of("sleptMs", capped);
    }

    /** Controlled test endpoint: returns HTTP 500 so the 5xx panel can be demonstrated. */
    @GetMapping("/api/error")
    public Map<String, String> error() {
        throw new IllegalStateException("Simulated server error for monitoring demo");
    }
}
