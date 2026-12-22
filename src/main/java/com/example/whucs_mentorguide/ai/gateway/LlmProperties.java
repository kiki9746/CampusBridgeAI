package com.example.whucs_mentorguide.ai.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 大模型密钥集中配置。
 * 安全约定：真实 Key 只来自服务器环境变量，绝不写入前端、数据库或 Git；
 * ai_model_configs.api_key_ref 只保存环境变量名（密钥引用）。
 */
@Component
public class LlmProperties {

    @Value("${ai.config.deepseek.apiKey:}")
    private String deepseekApiKey;
    @Value("${ai.config.deepseek.baseUrl:https://api.deepseek.com/v1}")
    private String deepseekBaseUrl;
    @Value("${ai.config.deepseek.model:deepseek-chat}")
    private String deepseekModel;

    @Value("${ai.config.qwen.apiKey:}")
    private String qwenApiKey;
    @Value("${ai.config.qwen.baseUrl:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String qwenBaseUrl;
    @Value("${ai.config.qwen.model:qwen-plus}")
    private String qwenModel;

    @Value("${ai.config.compatible.apiKey:}")
    private String compatibleApiKey;
    @Value("${ai.config.compatible.baseUrl:}")
    private String compatibleBaseUrl;
    @Value("${ai.config.compatible.model:}")
    private String compatibleModel;

    /** 占位符 / 空值一律视为未配置，避免把示例值当成真实密钥发出去 */
    public static boolean isRealKey(String key) {
        if (key == null) return false;
        String k = key.trim();
        if (k.isEmpty() || k.startsWith("<") || k.contains("your-") || k.contains("placeholder")) return false;
        return k.length() >= 8;
    }

    public String getDeepseekApiKey() { return deepseekApiKey; }
    public String getDeepseekBaseUrl() { return deepseekBaseUrl; }
    public String getDeepseekModel() { return deepseekModel; }
    public String getQwenApiKey() { return qwenApiKey; }
    public String getQwenBaseUrl() { return qwenBaseUrl; }
    public String getQwenModel() { return qwenModel; }
    public String getCompatibleApiKey() { return compatibleApiKey; }
    public String getCompatibleBaseUrl() { return compatibleBaseUrl; }
    public String getCompatibleModel() { return compatibleModel; }
}
