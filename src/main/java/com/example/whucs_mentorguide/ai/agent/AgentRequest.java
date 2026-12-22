package com.example.whucs_mentorguide.ai.agent;

import lombok.Data;

import java.util.Map;

@Data
public class AgentRequest {
    private Integer userId;
    private String username;
    private String question;
    private Map<String, Object> params;

    public String param(String key, String defaultValue) {
        if (params == null || params.get(key) == null) return defaultValue;
        return String.valueOf(params.get(key));
    }
    public int intParam(String key, int defaultValue) {
        try { return Integer.parseInt(param(key, String.valueOf(defaultValue))); }
        catch (Exception e) { return defaultValue; }
    }
}
