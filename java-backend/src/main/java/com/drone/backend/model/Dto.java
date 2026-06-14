package com.drone.backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

public class Dto {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ROIRequest {
        private double initial_investment;
        private double monthly_cost;
        private double monthly_revenue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ROIResponse {
        private double monthly_profit;
        private double yearly_profit;
        private double roi_percentage;
        private Object break_even_months; // Can be Double or String ("∞")
        private String recommendation;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FlightTimeRequest {
        private double battery_capacity;
        private double drone_weight;
        private double payload_weight;
        @Builder.Default
        private String weather = "calm";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FlightTimeResponse {
        private double estimated_flight_time_minutes;
        private double estimated_range_km;
        private double total_weight_kg;
        private String recommendation;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatRequest {
        private String message;
        private List<Map<String, String>> conversation_history;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChatResponse {
        private String answer;
        private List<Map<String, Object>> sources;
        private boolean context_used;
        private String model;
        private String error;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HealthResponse {
        private String status;
        private int vector_db_docs;
        private boolean gemini_configured;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UploadResponse {
        private boolean success;
        private String message;
        private String filename;
        private int document_count;
        private String error;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UploadStatusResponse {
        private int total_documents;
        private String last_upload;
        private String storage_path;
    }
}
