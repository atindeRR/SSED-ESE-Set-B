package edu.lab.food;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

// Opt-in, fixed test responses for the lab. Nginx never proxies this path.
@RestController
@ConditionalOnProperty(name = "demo.enabled", havingValue = "true")
@RequestMapping("/internal/demo")
class DemoController {
    @GetMapping("/slow")
    String slow() throws InterruptedException {
        Thread.sleep(1600);
        return "Latency sample";
    }

    @GetMapping("/error")
    String error() {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
