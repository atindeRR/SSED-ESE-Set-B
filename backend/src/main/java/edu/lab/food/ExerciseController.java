package edu.lab.food;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("exercise")
class ExerciseController {
    // Fixed test input, reachable only inside the cluster or via port-forward.
    @GetMapping("/exercise/slow")
    String slow() throws InterruptedException {
        Thread.sleep(1450);
        return "simulated delay";
    }

    @GetMapping("/exercise/error")
    ResponseEntity<String> error() {
        return ResponseEntity.status(503).body("simulated failure");
    }
}
