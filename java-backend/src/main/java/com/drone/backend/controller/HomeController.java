package com.drone.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        Map<String, String> res = new HashMap<>();
        res.put("message", "Drone Intelligence System running");
        return res;
    }

    @GetMapping("/health")
    public Map<String, String> healthCheck() {
        Map<String, String> res = new HashMap<>();
        res.put("status", "healthy");
        res.put("timestamp", Instant.now().toString());
        res.put("service", "Drone Intelligence System API");
        return res;
    }

    @GetMapping("/api/profile")
    public Map<String, String> getProfile() {
        Map<String, String> res = new HashMap<>();
        res.put("name", "Prajwal M P");
        res.put("role", "Drone Intelligence Admin");
        res.put("email", "prajwal@example.com");
        res.put("initials", "PM");
        res.put("badge", "Pro Member");
        return res;
    }

    @GetMapping("/api/dashboard")
    public Map<String, Object> dashboardStats() {
        Map<String, Object> res = new HashMap<>();
        res.put("missions", 1248);
        res.put("drones", 36);
        res.put("compliance", 98);
        res.put("revenue", 460000);
        res.put("queries", 127);
        res.put("calculations", 43);
        res.put("reports", 18);
        return res;
    }
}
