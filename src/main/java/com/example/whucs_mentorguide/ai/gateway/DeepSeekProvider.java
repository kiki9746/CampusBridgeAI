package com.example.whucs_mentorguide.ai.gateway;

import org.springframework.stereotype.Component;

/** 模型 A：DeepSeek，负责复杂推理与匹配解释 */
@Component
public class DeepSeekProvider implements LlmProvider {

    private final LlmProperties props;
    private final OpenAiCompatibleClient client;

    public DeepSeekProvider(LlmProperties props, OpenAiCompatibleClient client) {
        this.props = props;
        this.client = client;
    }

    @Override public String getProviderName() { return "deepseek"; }
    @Override public String getModelName() { return props.getDeepseekModel(); }
    @Override public boolean isAvailable() {
        return LlmProperties.isRealKey(props.getDeepseekApiKey()) && !props.getDeepseekBaseUrl().isBlank();
    }
    @Override public String chat(String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds) {
        return client.chat(props.getDeepseekBaseUrl(), props.getDeepseekApiKey().trim(),
                props.getDeepseekModel(), systemPrompt, userPrompt, maxTokens, timeoutSeconds);
    }
}
