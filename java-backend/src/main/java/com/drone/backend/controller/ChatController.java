package com.drone.backend.controller;

import com.drone.backend.model.Dto.ChatRequest;
import com.drone.backend.model.Dto.ChatResponse;
import com.drone.backend.model.Dto.HealthResponse;
import com.drone.backend.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    @Autowired
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/message")
    public ChatResponse chatMessage(@RequestBody ChatRequest request) {
        return chatService.generateResponse(request);
    }

    @GetMapping("/health")
    public HealthResponse chatHealth() {
        return chatService.checkHealth();
    }

    @PostMapping("/ingest")
    public Map<String, Object> triggerIngestion() {
        return chatService.triggerIngestion();
    }
}
