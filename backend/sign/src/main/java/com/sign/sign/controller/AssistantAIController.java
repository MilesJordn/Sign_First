package com.sign.sign.controller;

import com.sign.sign.dto.AssistantReply;
import com.sign.sign.service.ai.AssistantAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant/ai")
@RequiredArgsConstructor
public class AssistantAIController {

    private final AssistantAIService assistantAIService;

    @PostMapping("/chat")
    public AssistantReply chat(@RequestParam Long userId, @RequestParam String message) {
        return assistantAIService.chatWithAssistant(userId, message);
    }
}
