package com.example.whucs_mentorguide.ai.agent;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class AgentResult {
    private String agent;
    private String displayName;
    private List<String> tools = new ArrayList<>();
    /** 真实候选数据，每条至少含 id/title/score，来自数据库 */
    private List<Map<String, Object>> candidates = new ArrayList<>();
    /** LLM 或本地规则生成的解释 */
    private String explanation;
    private String provider;
    private String model;
    private boolean fallbackUsed;
    private long latencyMs;
    private List<String> suggestions = new ArrayList<>();
}
