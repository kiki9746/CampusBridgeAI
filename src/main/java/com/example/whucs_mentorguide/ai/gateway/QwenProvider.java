package com.example.whucs_mentorguide.ai.gateway;

import org.springframework.stereotype.Component;

/** 模型 B：通义千问（OpenAI 兼容模式），负责学习问答与资料总结 */
@Component
public class QwenProvider implements LlmProvider {

    private final LlmProperties props;
    private final OpenAiCompatibleClient client;

    public QwenProvider(LlmProperties props, OpenAiCompatibleClient client) {
        this.props = props;
        this.client = client;
    }

    @Override public String getProviderName() { return "qwen"; }
    @Override public String getModelName() { return props.getQwenModel(); }
    @Override public boolean isAvailable() {
        return LlmProperties.isRealKey(props.getQwenApiKey()) && !props.getQwenBaseUrl().isBlank();
    }
    @Override public String chat(String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds) {
        return client.chat(props.getQwenBaseUrl(), props.getQwenApiKey().trim(),
                props.getQwenModel(), systemPrompt, userPrompt, maxTokens, timeoutSeconds);
    }
}
