package com.drone.backend.controller;

import com.drone.backend.model.Dto.FlightTimeRequest;
import com.drone.backend.model.Dto.FlightTimeResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class FlightTimeController {

    private static final Map<String, Double> WEATHER_MULTIPLIERS = new HashMap<>();
    static {
        WEATHER_MULTIPLIERS.put("calm", 1.0);
        WEATHER_MULTIPLIERS.put("windy", 0.85);
        WEATHER_MULTIPLIERS.put("rainy", 0.7);
    }

    @PostMapping("/calculate/flight-time")
    public FlightTimeResponse calculateFlightTime(@RequestBody FlightTimeRequest request) {
        String weather = request.getWeather();
        if (weather == null) {
            weather = "calm";
        }
        double weatherMultiplier = WEATHER_MULTIPLIERS.getOrDefault(weather.toLowerCase(), 1.0);
        double totalWeight = request.getDrone_weight() + request.getPayload_weight();

        double estimatedTime = 0;
        if (totalWeight > 0 && request.getBattery_capacity() > 0) {
            estimatedTime = ((request.getBattery_capacity() / (totalWeight * 0.15)) * weatherMultiplier);
        }

        double rangeKm = estimatedTime * 45 / 60; // convert to hours, multiply by 45 km/h speed

        String recommendation;
        if (request.getDrone_weight() > 0) {
            double payloadRatio = (request.getPayload_weight() / request.getDrone_weight()) * 100;
            if (payloadRatio <= 20) {
                recommendation = "Great! Your payload is within optimal range.";
            } else {
                recommendation = "Keep payload under 20% of drone weight for optimal endurance.";
            }
        } else {
            recommendation = "Enter drone weight and payload to get recommendations.";
        }

        return FlightTimeResponse.builder()
                .estimated_flight_time_minutes(round(estimatedTime, 1))
                .estimated_range_km(round(rangeKm, 1))
                .total_weight_kg(round(totalWeight, 1))
                .recommendation(recommendation)
                .build();
    }

    private double round(double value, int places) {
        double scale = Math.pow(10, places);
        return Math.round(value * scale) / scale;
    }
}
