package com.drone.backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

public class AnalyticsDto {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UsageStats {
        private int total_queries;
        private int total_calculations;
        private int total_chat_messages;
        private int total_document_uploads;
        private int active_users;
        private double avg_response_time_ms;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PopularQuery {
        private String query;
        private int count;
        private String category;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PerformanceMetric {
        private String endpoint;
        private double avg_response_time_ms;
        private int total_requests;
        private double success_rate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AnalyticsResponse {
        private UsageStats usage_stats;
        private List<PopularQuery> popular_queries;
        private List<PerformanceMetric> performance_metrics;
        private String time_period;
        private String generated_at;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QueryLog {
        private String query;
        private String category;
        private double response_time_ms;
        private String timestamp;
        private boolean success;
        private String user_id;
    }
}
