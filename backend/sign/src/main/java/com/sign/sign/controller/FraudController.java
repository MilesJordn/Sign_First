package com.sign.sign.controller;

import com.sign.sign.dto.FraudCheckRequest;
import com.sign.sign.dto.FraudCheckResult;
import com.sign.sign.service.ai.FraudDetectionAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudDetectionAIService fraudDetectionAIService;
    private final SimpMessagingTemplate messagingTemplate; // WebSocket notifications

    @PostMapping("/check")
    public ResponseEntity<FraudCheckResult> checkFraud(@RequestBody FraudCheckRequest request) {
        FraudCheckResult result = fraudDetectionAIService.checkFraud(request);

        if (result.isSuspicious()) {
            // Notify admins in real-time
            messagingTemplate.convertAndSend("/topic/alerts", result);
        }

        return ResponseEntity.ok(result);
    }
}
