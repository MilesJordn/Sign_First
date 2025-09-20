package com.sign.sign.controller;

import com.sign.sign.dto.AssistantReply;
import com.sign.sign.service.ai.AssistantAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantAIService assistantAIService;

    @PostMapping("/chat")
    public ResponseEntity<AssistantReply> chat(@RequestBody Map<String, String> body) {
        Long userId = Long.valueOf(body.get("userId"));
        String message = body.get("message");

        AssistantReply reply = assistantAIService.chatWithAssistant(userId, message);
        return ResponseEntity.ok(reply);
    }
}
