package com.ecoenergy.ecoenergyapi.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;

@RestController
@RequestMapping("/api")
public class HealthController {
    private final Clock clock;
    public HealthController(Clock clock){
        this.clock = clock;
    }
    @GetMapping("/health")
    public HealthResponse healthReply(){
        return new HealthResponse("UP", "ecoenergyapi", clock.instant());
    }
}
