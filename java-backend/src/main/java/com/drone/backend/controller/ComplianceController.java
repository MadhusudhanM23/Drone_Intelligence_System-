package com.drone.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class ComplianceController {

    private static final String[] NO_FLY_KEYWORDS = {"airport", "defense", "military", "border"};

    @PostMapping("/check/compliance")
    public Map<String, Object> checkCompliance(
            @RequestParam("drone_weight") double droneWeight,
            @RequestParam("purpose") String purpose,
            @RequestParam("location") String location
    ) {
        Map<String, Object> response = new HashMap<>();
        String locationLower = location.toLowerCase();
        String purposeLower = purpose.toLowerCase();

        for (String keyword : NO_FLY_KEYWORDS) {
            if (locationLower.contains(keyword)) {
                response.put("allowed", false);
                response.put("reason", "Flying near " + keyword + " areas is prohibited");
                response.put("permit_required", "Special government permission");
                return response;
            }
        }

        if (!purposeLower.equals("commercial") && !purposeLower.equals("recreational")) {
            response.put("allowed", false);
            response.put("reason", "Invalid purpose type");
            response.put("permit_required", "Specify commercial or recreational");
            return response;
        }

        if (purposeLower.equals("commercial")) {
            if (droneWeight > 2) {
                response.put("allowed", true);
                response.put("reason", "Commercial flight allowed with restrictions");
                response.put("permit_required", "DGCA license, drone registration, flight permission");
            } else {
                response.put("allowed", true);
                response.put("reason", "Light commercial drone allowed");
                response.put("permit_required", "Drone registration");
            }
        } else {
            response.put("allowed", true);
            response.put("reason", "Recreational flight allowed in permitted areas");
            response.put("permit_required", "Basic drone registration");
        }

        return response;
    }
}
