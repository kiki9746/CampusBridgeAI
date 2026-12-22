package com.example.whucs_mentorguide.ai.gateway;

/**
 * 统一大模型提供方接口。
 * 所有实现均为 OpenAI 兼容的 /chat/completions 协议，便于接入多家服务商；
 * LocalRuleProvider 是不联网的降级实现，用于未配置密钥或模型全部失败时兜底。
 */
public interface LlmProvider {

    String getProviderName();

    String getModelName();

    /** 当前是否具备真实调用条件（密钥已配置且地址有效） */
    boolean isAvailable();

    /** 同步对话；失败时抛出异常，由 LlmGateway 统一降级与记录日志 */
    String chat(String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds);
}
