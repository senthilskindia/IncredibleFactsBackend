package com.incrediblefacts.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

// Simple check used by the app and the admin portal's System Status page.
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        // timeZone: the zone used for scheduling (the admin portal shows it).
        return Map.of("status", "UP", "time", Instant.now().toString(),
                "timeZone", java.util.TimeZone.getDefault().getID());
    }
}
