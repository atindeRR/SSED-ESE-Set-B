package edu.lab.food;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/demo")
@ConditionalOnProperty(name = "food.monitoring-demo.enabled", havingValue = "true")
class MonitoringDemoController {
    @GetMapping("/slow")
    String slow() throws InterruptedException {
        Thread.sleep(1600);
        return "Controlled latency sample";
    }

    @GetMapping("/error")
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    String error() {
        return "Controlled error sample";
    }
}
