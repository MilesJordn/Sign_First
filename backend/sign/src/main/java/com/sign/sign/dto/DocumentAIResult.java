package com.sign.sign.dto;

import lombok.Data;
import java.util.List;

@Data
public class DocumentAIResult {
    private String text;          // Extracted text
    private String summary;       // AI-generated summary
    private List<String> entities; // Named entities (people, dates, etc.)
    private Double fraudScore;    // Probability of fraud (0.0 - 1.0)
}
