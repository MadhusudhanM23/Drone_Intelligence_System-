package com.drone.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.drone.backend.model.AnalyticsDto.AnalyticsResponse;
import com.drone.backend.model.AnalyticsDto.PopularQuery;
import com.drone.backend.model.AnalyticsDto.PerformanceMetric;
import com.drone.backend.model.AnalyticsDto.UsageStats;
import com.drone.backend.model.AnalyticsDto.QueryLog;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private static final String ANALYTICS_FILE_PATH = "data/analytics_data.json";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @SuppressWarnings("unchecked")
    private synchronized Map<String, Object> loadAnalytics() {
        File file = new File(ANALYTICS_FILE_PATH);
        if (file.exists() && file.isFile()) {
            try {
                return objectMapper.readValue(file, Map.class);
            } catch (IOException e) {
                System.err.println("Error reading analytics file, resetting: " + e.getMessage());
            }
        }
        Map<String, Object> defaultData = new HashMap<>();
        defaultData.put("queries", new ArrayList<>());
        defaultData.put("calculations", new ArrayList<>());
        defaultData.put("chat_messages", new ArrayList<>());
        defaultData.put("uploads", new ArrayList<>());
        defaultData.put("performance", new ArrayList<>());
        return defaultData;
    }

    private synchronized void saveAnalytics(Map<String, Object> data) {
        try {
            File file = new File(ANALYTICS_FILE_PATH);
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, data);
        } catch (IOException e) {
            System.err.println("Error saving analytics file: " + e.getMessage());
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<AnalyticsResponse> getAnalyticsStats(@RequestParam(value = "days", defaultValue = "30") int days) {
        try {
            Map<String, Object> data = loadAnalytics();
            Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);

            List<Map<String, Object>> queries = (List<Map<String, Object>>) data.getOrDefault("queries", new ArrayList<>());
            List<Map<String, Object>> calculations = (List<Map<String, Object>>) data.getOrDefault("calculations", new ArrayList<>());
            List<Map<String, Object>> chatMessages = (List<Map<String, Object>>) data.getOrDefault("chat_messages", new ArrayList<>());
            List<Map<String, Object>> uploads = (List<Map<String, Object>>) data.getOrDefault("uploads", new ArrayList<>());
            List<Map<String, Object>> performance = (List<Map<String, Object>>) data.getOrDefault("performance", new ArrayList<>());

            List<Map<String, Object>> recentQueries = filterRecent(queries, cutoff);
            List<Map<String, Object>> recentCalcs = filterRecent(calculations, cutoff);
            List<Map<String, Object>> recentChats = filterRecent(chatMessages, cutoff);
            List<Map<String, Object>> recentUploads = filterRecent(uploads, cutoff);

            Set<String> activeUsers = recentQueries.stream()
                    .map(q -> (String) q.getOrDefault("user_id", "anonymous"))
                    .collect(Collectors.toSet());

            double avgResponseTime = recentQueries.isEmpty() ? 0 : recentQueries.stream()
                    .mapToDouble(q -> ((Number) q.getOrDefault("response_time_ms", 0.0)).doubleValue())
                    .average().orElse(0.0);

            UsageStats usageStats = UsageStats.builder()
                    .total_queries(recentQueries.size())
                    .total_calculations(recentCalcs.size())
                    .total_chat_messages(recentChats.size())
                    .total_document_uploads(recentUploads.size())
                    .active_users(activeUsers.size())
                    .avg_response_time_ms(avgResponseTime)
                    .build();

            // Count occurrences of queries
            Map<String, Integer> queryCounts = new HashMap<>();
            for (Map<String, Object> q : recentQueries) {
                String queryText = (String) q.getOrDefault("query", "");
                if (queryText.length() > 100) {
                    queryText = queryText.substring(0, 100);
                }
                queryCounts.put(queryText, queryCounts.getOrDefault(queryText, 0) + 1);
            }

            List<PopularQuery> popularQueries = queryCounts.entrySet().stream()
                    .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                    .limit(10)
                    .map(entry -> PopularQuery.builder()
                            .query(entry.getKey())
                            .count(entry.getValue())
                            .category(categorizeQuery(entry.getKey()))
                            .build())
                    .collect(Collectors.toList());

            // Endpoint performance metrics
            Map<String, List<Double>> endpointTimes = new HashMap<>();
            Map<String, List<Boolean>> endpointSuccess = new HashMap<>();

            for (Map<String, Object> perf : performance) {
                String timestampStr = (String) perf.get("timestamp");
                if (timestampStr != null && Instant.parse(timestampStr).isAfter(cutoff)) {
                    String endpoint = (String) perf.get("endpoint");
                    double rTime = ((Number) perf.getOrDefault("response_time_ms", 0.0)).doubleValue();
                    boolean success = (Boolean) perf.getOrDefault("success", true);

                    endpointTimes.computeIfAbsent(endpoint, k -> new ArrayList<>()).add(rTime);
                    endpointSuccess.computeIfAbsent(endpoint, k -> new ArrayList<>()).add(success);
                }
            }

            List<PerformanceMetric> performanceMetrics = new ArrayList<>();
            for (String endpoint : endpointTimes.keySet()) {
                List<Double> times = endpointTimes.get(endpoint);
                List<Boolean> successList = endpointSuccess.get(endpoint);

                double avgTime = times.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                long successCount = successList.stream().filter(s -> s).count();
                double successRate = successList.isEmpty() ? 0.0 : ((double) successCount / successList.size()) * 100.0;

                performanceMetrics.add(PerformanceMetric.builder()
                        .endpoint(endpoint)
                        .avg_response_time_ms(avgTime)
                        .total_requests(times.size())
                        .success_rate(successRate)
                        .build());
            }

            AnalyticsResponse response = AnalyticsResponse.builder()
                    .usage_stats(usageStats)
                    .popular_queries(popularQueries)
                    .performance_metrics(performanceMetrics)
                    .time_period("Last " + days + " days")
                    .generated_at(Instant.now().toString())
                    .build();

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/log/query")
    public Map<String, Object> logQuery(@RequestBody QueryLog log) {
        Map<String, Object> data = loadAnalytics();
        List<Map<String, Object>> queries = (List<Map<String, Object>>) data.getOrDefault("queries", new ArrayList<>());

        Map<String, Object> logMap = new HashMap<>();
        logMap.put("query", log.getQuery());
        logMap.put("category", log.getCategory());
        logMap.put("response_time_ms", log.getResponse_time_ms());
        logMap.put("timestamp", log.getTimestamp() != null ? log.getTimestamp() : Instant.now().toString());
        logMap.put("success", log.isSuccess());
        logMap.put("user_id", log.getUser_id() != null ? log.getUser_id() : "anonymous");

        queries.add(logMap);
        if (queries.size() > 10000) {
            queries = queries.subList(queries.size() - 10000, queries.size());
        }
        data.put("queries", queries);
        saveAnalytics(data);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "Query logged");
        return res;
    }

    @PostMapping("/log/calculation")
    public Map<String, Object> logCalculation(
            @RequestParam("calculation_type") String calculationType,
            @RequestParam("response_time_ms") double responseTimeMs,
            @RequestParam(value = "success", defaultValue = "true") boolean success
    ) {
        Map<String, Object> data = loadAnalytics();
        List<Map<String, Object>> calculations = (List<Map<String, Object>>) data.getOrDefault("calculations", new ArrayList<>());

        Map<String, Object> logMap = new HashMap<>();
        logMap.put("type", calculationType);
        logMap.put("response_time_ms", responseTimeMs);
        logMap.put("success", success);
        logMap.put("timestamp", Instant.now().toString());

        calculations.add(logMap);
        if (calculations.size() > 10000) {
            calculations = calculations.subList(calculations.size() - 10000, calculations.size());
        }
        data.put("calculations", calculations);
        saveAnalytics(data);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "Calculation logged");
        return res;
    }

    @PostMapping("/log/chat")
    public Map<String, Object> logChatMessage(
            @RequestParam("message_length") int messageLength,
            @RequestParam("response_time_ms") double responseTimeMs,
            @RequestParam(value = "has_context", defaultValue = "false") boolean hasContext
    ) {
        Map<String, Object> data = loadAnalytics();
        List<Map<String, Object>> chatMessages = (List<Map<String, Object>>) data.getOrDefault("chat_messages", new ArrayList<>());

        Map<String, Object> logMap = new HashMap<>();
        logMap.put("message_length", messageLength);
        logMap.put("response_time_ms", responseTimeMs);
        logMap.put("has_context", hasContext);
        logMap.put("timestamp", Instant.now().toString());

        chatMessages.add(logMap);
        if (chatMessages.size() > 10000) {
            chatMessages = chatMessages.subList(chatMessages.size() - 10000, chatMessages.size());
        }
        data.put("chat_messages", chatMessages);
        saveAnalytics(data);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "Chat message logged");
        return res;
    }

    @GetMapping("/popular-topics")
    public Map<String, Object> getPopularTopics(@RequestParam(value = "days", defaultValue = "30") int days) {
        Map<String, Object> data = loadAnalytics();
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);

        List<Map<String, Object>> queries = (List<Map<String, Object>>) data.getOrDefault("queries", new ArrayList<>());
        List<Map<String, Object>> recentQueries = filterRecent(queries, cutoff);

        Map<String, Integer> topicCounts = new HashMap<>();
        for (Map<String, Object> q : recentQueries) {
            String query = (String) q.getOrDefault("query", "");
            String category = categorizeQuery(query);
            topicCounts.put(category, topicCounts.getOrDefault(category, 0) + 1);
        }

        List<Map<String, Object>> topics = topicCounts.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .map(e -> {
                    Map<String, Object> t = new HashMap<>();
                    t.put("category", e.getKey());
                    t.put("count", e.getValue());
                    return t;
                })
                .collect(Collectors.toList());

        Map<String, Object> res = new HashMap<>();
        res.put("topics", topics);
        res.put("total_queries", recentQueries.size());
        res.put("time_period", "Last " + days + " days");
        return res;
    }

    @GetMapping("/performance-summary")
    public Map<String, Object> getPerformanceSummary() {
        Map<String, Object> data = loadAnalytics();
        List<Map<String, Object>> queries = (List<Map<String, Object>>) data.getOrDefault("queries", new ArrayList<>());
        List<Map<String, Object>> calculations = (List<Map<String, Object>>) data.getOrDefault("calculations", new ArrayList<>());
        List<Map<String, Object>> chatMessages = (List<Map<String, Object>>) data.getOrDefault("chat_messages", new ArrayList<>());

        int totalRequests = queries.size() + calculations.size() + chatMessages.size();
        double avgResponse = queries.isEmpty() ? 0.0 : queries.stream()
                .mapToDouble(q -> ((Number) q.getOrDefault("response_time_ms", 0.0)).doubleValue())
                .average().orElse(0.0);

        Map<String, Object> res = new HashMap<>();
        res.put("total_requests", totalRequests);
        res.put("avg_response_time_ms", avgResponse);
        res.put("uptime_hours", 720); // Static placeholder as in python
        res.put("success_rate", 98.5);
        res.put("last_updated", Instant.now().toString());
        return res;
    }

    @DeleteMapping("/clear")
    public Map<String, Object> clearAnalytics() {
        File file = new File(ANALYTICS_FILE_PATH);
        if (file.exists() && file.isFile()) {
            file.delete();
        }
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "Analytics data cleared");
        return res;
    }

    private List<Map<String, Object>> filterRecent(List<Map<String, Object>> items, Instant cutoff) {
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> item : items) {
            String tsStr = (String) item.get("timestamp");
            if (tsStr != null) {
                try {
                    Instant ts = Instant.parse(tsStr);
                    if (ts.isAfter(cutoff)) {
                        filtered.add(item);
                    }
                } catch (Exception e) {
                    // Ignore parsing errors
                }
            }
        }
        return filtered;
    }

    private String categorizeQuery(String query) {
        String queryLower = query.toLowerCase();
        if (queryLower.contains("regulation") || queryLower.contains("rule") || queryLower.contains("dgca") || queryLower.contains("permit") || queryLower.contains("license")) {
            return "regulations";
        } else if (queryLower.contains("drone") || queryLower.contains("model") || queryLower.contains("price") || queryLower.contains("specification") || queryLower.contains("buy")) {
            return "drones";
        } else if (queryLower.contains("flight") || queryLower.contains("time") || queryLower.contains("battery") || queryLower.contains("range")) {
            return "flight_calculations";
        } else if (queryLower.contains("roi") || queryLower.contains("profit") || queryLower.contains("investment") || queryLower.contains("cost")) {
            return "business_roi";
        } else if (queryLower.contains("agriculture") || queryLower.contains("farm") || queryLower.contains("crop") || queryLower.contains("spray")) {
            return "agriculture";
        } else if (queryLower.contains("surveillance") || queryLower.contains("security") || queryLower.contains("monitoring")) {
            return "surveillance";
        } else if (queryLower.contains("photo") || queryLower.contains("video") || queryLower.contains("camera") || queryLower.contains("media")) {
            return "media";
        } else {
            return "general";
        }
    }
}
