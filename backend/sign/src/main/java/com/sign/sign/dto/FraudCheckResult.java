package com.sign.sign.dto;

import lombok.Data;

@Data
public class FraudCheckResult {
    private boolean fraudDetected;
    private String details;
    private double confidence;

    public boolean isSuspicious() {
        return fraudDetected;
    }
}
