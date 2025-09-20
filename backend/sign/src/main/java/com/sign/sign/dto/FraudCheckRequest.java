package com.sign.sign.dto;

import lombok.Data;

@Data
public class FraudCheckRequest {
    private Long userId;
    private String action;
    private String timestamp;
    private String ipAddress;
}
