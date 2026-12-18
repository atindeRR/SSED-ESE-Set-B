package edu.lab.food;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@Profile("latency-test")
@RestController
class LatencyTestController {
  @GetMapping("/test/slow")
  String slow() throws InterruptedException {
    Thread.sleep(1500);
    return "test";
  }
}
