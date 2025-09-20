package com.sign.sign.controller;

import com.sign.sign.dto.FraudCheckRequest;
import com.sign.sign.dto.FraudCheckResult;
import com.sign.sign.service.ai.FraudDetectionAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fraud/ai")
@RequiredArgsConstructor
public class FraudDetectionAIController {

    private final FraudDetectionAIService fraudDetectionAIService;

    @PostMapping("/check")
    public FraudCheckResult check(@RequestBody FraudCheckRequest request) {
        return fraudDetectionAIService.checkFraud(request);
    }
}
