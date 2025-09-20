package com.sign.sign.dto;

import lombok.Data;

@Data
public class SignatureVerificationResult {
    private boolean match;
    private double confidence;
}
