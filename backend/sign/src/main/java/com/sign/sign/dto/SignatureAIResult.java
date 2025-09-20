package com.sign.sign.dto;

import lombok.Data;

@Data
public class SignatureAIResult {
    private boolean match;      // true if signature matches
    private double confidence;  // confidence score from AI
}
