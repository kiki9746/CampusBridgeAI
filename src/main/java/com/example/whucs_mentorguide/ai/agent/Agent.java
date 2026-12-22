package com.example.whucs_mentorguide.ai.agent;

import java.util.List;

/** 专业 Agent 统一契约：每个实现都必须调用真实业务工具，而不是换名字的聊天框 */
public interface Agent {
    String getName();
    String getDisplayName();
    String getDescription();
    List<String> getTools();
    AgentResult execute(AgentRequest request);
}
