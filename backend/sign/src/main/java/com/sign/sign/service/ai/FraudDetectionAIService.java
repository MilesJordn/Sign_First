package com.sign.sign.service.ai;

import com.sign.sign.dto.FraudCheckRequest;
import com.sign.sign.dto.FraudCheckResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class FraudDetectionAIService {

    private final RestTemplate restTemplate;

    @Value("${ai.fraud.url:http://localhost:5004/api/ai/fraud/check}")
    private String fraudAIUrl;

    public FraudCheckResult checkFraud(FraudCheckRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<FraudCheckRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<FraudCheckResult> response =
                restTemplate.postForEntity(fraudAIUrl, entity, FraudCheckResult.class);

        return response.getBody() != null ? response.getBody() : new FraudCheckResult();
    }
}
