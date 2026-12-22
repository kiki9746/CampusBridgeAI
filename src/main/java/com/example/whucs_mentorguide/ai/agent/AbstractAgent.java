package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.ai.gateway.LlmResponse;
import com.example.whucs_mentorguide.ai.tools.BusinessTools;
import jakarta.annotation.Resource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class AbstractAgent implements Agent {

    @Resource protected BusinessTools tools;
    @Resource protected LlmGateway gateway;

    protected AgentResult base(AgentRequest req) {
        AgentResult r = new AgentResult();
        r.setAgent(getName());
        r.setDisplayName(getDisplayName());
        r.setTools(new ArrayList<>(getTools()));
        return r;
    }

    protected Map<String, Object> cand(Object id, String title, double score,
                                       String type, String detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("score", score);
        m.put("type", type);
        m.put("detail", detail);
        return m;
    }

    /** 候选清单必须以 "- " 行给出，供本地规则引擎与在线模型共同消费 */
    protected String buildPrompt(String header, List<Map<String, Object>> candidates) {
        StringBuilder sb = new StringBuilder(header).append("\n\n");
        int n = Math.min(candidates.size(), 8);
        for (int i = 0; i < n; i++) {
            Map<String, Object> c = candidates.get(i);
            sb.append("- ").append(c.get("title"))
              .append("（匹配得分 ").append(c.get("score"))
              .append("；").append(c.get("detail")).append("）\n");
        }
        return sb.toString();
    }

    protected void ask(AgentResult result, String task, String system, String user, String operator) {
        LlmResponse resp = gateway.chat(task, system, user, operator);
        result.setExplanation(resp.getContent());
        result.setProvider(resp.getProvider());
        result.setModel(resp.getModel());
        result.setFallbackUsed(resp.isFallbackUsed());
        result.setLatencyMs(resp.getLatencyMs());
    }

    protected String system(String task, String role) {
        return "TASK=" + task + "\n" + role
                + "\n严格要求：只能分析下方提供的真实候选数据，不得虚构导师、项目、名额或文档；"
                + "生成的建议是辅助内容，不代表教师正式意见或课程成绩。";
    }
}
