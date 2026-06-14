package com.drone.backend.service;

import com.drone.backend.model.Dto.ChatRequest;
import com.drone.backend.model.Dto.ChatResponse;
import com.drone.backend.model.Dto.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class ChatService {

    private final RestTemplate restTemplate;

    @Value("${rag.service.url:http://localhost:8001}")
    private String ragServiceUrl;

    public ChatService() {
        this.restTemplate = new RestTemplate();
    }

    public ChatResponse generateResponse(ChatRequest request) {
        try {
            String url = ragServiceUrl + "/chat/message";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<ChatRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<ChatResponse> response = restTemplate.postForEntity(url, entity, ChatResponse.class);
            return response.getBody();
        } catch (Exception e) {
            return ChatResponse.builder()
                    .answer("Fallback: Error communicating with RAG service: " + e.getMessage())
                    .context_used(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    public HealthResponse checkHealth() {
        try {
            String url = ragServiceUrl + "/chat/health";
            ResponseEntity<HealthResponse> response = restTemplate.getForEntity(url, HealthResponse.class);
            return response.getBody();
        } catch (Exception e) {
            return HealthResponse.builder()
                    .status("error: " + e.getMessage())
                    .vector_db_docs(0)
                    .gemini_configured(false)
                    .build();
        }
    }

    public Map<String, Object> triggerIngestion() {
        try {
            String url = ragServiceUrl + "/chat/ingest";
            ResponseEntity<Map> response = restTemplate.postForEntity(url, null, Map.class);
            return response.getBody();
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", e.getMessage());
            return errorResponse;
        }
    }

    public Map<String, Object> forwardDocument(String content, String filename, String originalFilename, String timestamp) {
        try {
            String url = ragServiceUrl + "/upload/document";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            String body = "content=" + java.net.URLEncoder.encode(content, "UTF-8") +
                    "&filename=" + java.net.URLEncoder.encode(filename, "UTF-8") +
                    "&original_filename=" + java.net.URLEncoder.encode(originalFilename, "UTF-8") +
                    "&timestamp=" + java.net.URLEncoder.encode(timestamp, "UTF-8");

            HttpEntity<String> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            return response.getBody();
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            return errorResponse;
        }
    }

    public int getDocumentCount() {
        try {
            String url = ragServiceUrl + "/upload/count";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getBody() != null && response.getBody().containsKey("count")) {
                return (Integer) response.getBody().get("count");
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
