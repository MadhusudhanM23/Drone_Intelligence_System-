package com.drone.backend.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class KpiWebSocketHandler extends TextWebSocketHandler {

    private static final List<WebSocketSession> sessions = new CopyOnWriteArrayList<>();
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Random random = new Random();
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private static final Map<String, Object> kpiData = new HashMap<>();
    private static final List<Map<String, String>> alerts = new ArrayList<>();

    static {
        kpiData.put("missions", 1248);
        kpiData.put("drones", 36);
        kpiData.put("compliance", 98);
        kpiData.put("revenue", 460000);
        kpiData.put("queries", 127);
        kpiData.put("calculations", 43);
        kpiData.put("reports", 18);
        kpiData.put("active_drones", 12);
        kpiData.put("missions_today", 8);
        kpiData.put("alerts", alerts);

        // Schedule periodic updates every 5 seconds
        scheduler.scheduleAtFixedRate(KpiWebSocketHandler::updateAndBroadcast, 5, 5, TimeUnit.SECONDS);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        System.out.println("✅ WebSocket client connected: " + session.getId() + ". Total connections: " + sessions.size());
        
        // Send initial state immediately
        sendKpiUpdate(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        System.out.println("🔴 WebSocket client disconnected: " + session.getId() + ". Total connections: " + sessions.size());
    }

    private static synchronized void updateAndBroadcast() {
        if (sessions.isEmpty()) {
            return;
        }

        String[] changeTypes = {"mission", "drone", "calculation", "alert", "compliance"};
        String changeType = changeTypes[random.nextInt(changeTypes.length)];

        switch (changeType) {
            case "mission":
                int missions = (int) kpiData.get("missions") + 1;
                int missionsToday = (int) kpiData.get("missions_today") + 1;
                kpiData.put("missions", missions);
                kpiData.put("missions_today", missionsToday);
                addAlert("mission_start", "🚁 New mission started - Mission #" + missions);
                break;

            case "drone":
                int activeDrones = random.nextInt(8) + 8; // 8 to 15
                kpiData.put("active_drones", activeDrones);
                addAlert("drone_status", "✈️ Active drones updated: " + activeDrones);
                break;

            case "calculation":
                kpiData.put("calculations", (int) kpiData.get("calculations") + 1);
                kpiData.put("queries", (int) kpiData.get("queries") + random.nextInt(3));
                break;

            case "alert":
                String[] alertMessages = {
                        "⚠️ Weather condition changed - Wind speed increased",
                        "✅ All drones passed compliance check",
                        "📊 Daily report generated",
                        "🔋 Battery optimization suggestion available"
                };
                String message = alertMessages[random.nextInt(alertMessages.length)];
                addAlert("system_alert", message);
                break;

            case "compliance":
                kpiData.put("compliance", random.nextInt(6) + 95); // 95 to 100
                kpiData.put("reports", (int) kpiData.get("reports") + random.nextInt(2));
                break;
        }

        // Broadcast to all active sessions
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    sendKpiUpdate(session);
                } catch (IOException e) {
                    System.err.println("Error broadcasting to session " + session.getId() + ": " + e.getMessage());
                }
            }
        }
    }

    private static void addAlert(String type, String message) {
        Map<String, String> alert = new HashMap<>();
        alert.put("type", type);
        alert.put("message", message);
        alert.put("timestamp", Instant.now().toString());

        alerts.add(alert);
        while (alerts.size() > 5) {
            alerts.remove(0);
        }
    }

    private static void sendKpiUpdate(WebSocketSession session) throws IOException {
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("type", "kpi_update");
        messageMap.put("data", kpiData);
        messageMap.put("timestamp", Instant.now().toString());

        String json = objectMapper.writeValueAsString(messageMap);
        session.sendMessage(new TextMessage(json));
    }
}
