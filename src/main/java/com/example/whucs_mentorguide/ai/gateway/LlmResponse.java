package com.example.whucs_mentorguide.ai.gateway;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LlmResponse {
    private String content;
    private String provider;
    private String model;
    private boolean fallbackUsed;
    private long latencyMs;
}
