package com.sign.sign.service.ai;

import com.sign.sign.dto.AssistantReply;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssistantAIService {

    private final RestTemplate restTemplate;

    @Value("${ai.assistant.url:http://localhost:5003/api/ai/assistant/chat}")
    private String assistantAIUrl;

    public AssistantReply chatWithAssistant(Long userId, String message) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("userId", userId);   // keep it Long, not String
        body.put("message", message);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<AssistantReply> response =
                restTemplate.postForEntity(assistantAIUrl, requestEntity, AssistantReply.class);

        return response.getBody() != null ? response.getBody() : new AssistantReply();
    }
}
