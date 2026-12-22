package com.example.whucs_mentorguide.ai.gateway;

import org.springframework.stereotype.Component;

/** 模型 C：任意 OpenAI 兼容备用模型，通过 COMPATIBLE_* 环境变量接入 */
@Component
public class CompatibleProvider implements LlmProvider {

    private final LlmProperties props;
    private final OpenAiCompatibleClient client;

    public CompatibleProvider(LlmProperties props, OpenAiCompatibleClient client) {
        this.props = props;
        this.client = client;
    }

    @Override public String getProviderName() { return "compatible"; }
    @Override public String getModelName() {
        return props.getCompatibleModel() == null || props.getCompatibleModel().isBlank()
                ? "compatible-model" : props.getCompatibleModel();
    }
    @Override public boolean isAvailable() {
        return LlmProperties.isRealKey(props.getCompatibleApiKey())
                && props.getCompatibleBaseUrl() != null && !props.getCompatibleBaseUrl().isBlank();
    }
    @Override public String chat(String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds) {
        return client.chat(props.getCompatibleBaseUrl(), props.getCompatibleApiKey().trim(),
                getModelName(), systemPrompt, userPrompt, maxTokens, timeoutSeconds);
    }
}
