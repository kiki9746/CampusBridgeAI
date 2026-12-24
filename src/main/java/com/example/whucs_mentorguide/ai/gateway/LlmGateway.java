package com.example.whucs_mentorguide.ai.gateway;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.entity.AiCallLog;
import com.example.whucs_mentorguide.entity.AiModelConfig;
import com.example.whucs_mentorguide.mapper.AiCallLogMapper;
import com.example.whucs_mentorguide.mapper.AiModelConfigMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 多模型总控调度器。
 * 职责：按任务类型选模型 → 调用 → 超时/异常处理 → 失败切换备用模型 → 全部失败走本地规则 → 记录调用日志。
 */
@Component
public class LlmGateway {

    private static final Logger log = LoggerFactory.getLogger(LlmGateway.class);

    @Resource private AiModelConfigMapper modelConfigMapper;
    @Resource private AiCallLogMapper callLogMapper;
    @Resource private LocalRuleProvider localRuleProvider;

    private final Map<String, LlmProvider> providers = new LinkedHashMap<>();

    public LlmGateway(List<LlmProvider> providerList) {
        for (LlmProvider p : providerList) providers.put(p.getProviderName(), p);
    }

    public LlmResponse chat(String taskType, String systemPrompt, String userPrompt, String operator) {
        long start = System.currentTimeMillis();
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getEnabled, 1)
                        .orderByAsc(AiModelConfig::getPriority));
        configs.sort(Comparator.comparingInt(c -> c.getPriority() == null ? 99 : c.getPriority()));

        String lastError = null;
        for (AiModelConfig cfg : configs) {
            if (!accepts(cfg, taskType)) continue;
            LlmProvider p = providers.get(cfg.getProvider());
            if (p == null || !p.isAvailable()) {
                lastError = cfg.getProvider() + " 未配置可用密钥";
                continue;
            }
            try {
                String content = p.chat(systemPrompt, userPrompt,
                        cfg.getMaxTokens() == null ? 1024 : cfg.getMaxTokens(),
                        cfg.getTimeoutSeconds() == null ? 30 : cfg.getTimeoutSeconds());
                long cost = System.currentTimeMillis() - start;
                writeLog(taskType, p, true, false, cost, systemPrompt, userPrompt, content, null, operator);
                return new LlmResponse(content, p.getProviderName(), p.getModelName(), false, cost);
            } catch (Exception e) {
                lastError = p.getProviderName() + ": " + e.getMessage();
                log.warn("模型调用失败，尝试备用模型：{}", lastError);
            }
        }

        // 全部在线模型不可用 → 本地规则降级
        String content = localRuleProvider.chat(systemPrompt, userPrompt, 0, 0);
        long cost = System.currentTimeMillis() - start;
        writeLog(taskType, localRuleProvider, true, true, cost, systemPrompt, userPrompt,
                content, lastError, operator);
        return new LlmResponse(content, localRuleProvider.getProviderName(),
                localRuleProvider.getModelName(), true, cost);
    }

    private boolean accepts(AiModelConfig cfg, String taskType) {
        if (cfg.getProvider().equals("local")) return false;
        String types = cfg.getTaskTypes();
        if (types == null || types.isBlank()) return true;
        if (types.contains("ALL") || types.contains("FALLBACK")) return true;
        for (String t : types.split(",")) {
            if (t.trim().equalsIgnoreCase(taskType)) return true;
        }
        return false;
    }

    /** 供管理后台展示各模型真实可用状态，不返回任何密钥内容 */
    public List<Map<String, Object>> status() {
        List<Map<String, Object>> out = new ArrayList<>();
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>().orderByAsc(AiModelConfig::getPriority));
        for (AiModelConfig c : configs) {
            LlmProvider p = providers.get(c.getProvider());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("provider", c.getProvider());
            m.put("modelName", c.getModelName());
            m.put("displayName", c.getDisplayName());
            m.put("taskTypes", c.getTaskTypes());
            m.put("enabled", c.getEnabled());
            m.put("priority", c.getPriority());
            m.put("apiKeyRef", c.getApiKeyRef());
            m.put("keyConfigured", p != null && p.isAvailable());
            m.put("baseUrl", c.getBaseUrl());
            out.add(m);
        }
        return out;
    }

    /** 测试指定模型配置是否可用：走真实 provider 调用，返回延迟与是否降级；不返回任何密钥 */
    public Map<String, Object> testModel(Long configId) {
        Map<String, Object> out = new LinkedHashMap<>();
        AiModelConfig cfg = modelConfigMapper.selectById(configId);
        if (cfg == null) {
            out.put("success", false);
            out.put("message", "模型配置不存在");
            return out;
        }
        out.put("provider", cfg.getProvider());
        out.put("modelName", cfg.getModelName());
        LlmProvider p = providers.get(cfg.getProvider());
        if (p == null || !p.isAvailable()) {
            out.put("success", false);
            out.put("message", "该提供方未配置可用密钥（请检查环境变量 " +
                    (cfg.getApiKeyRef() == null ? "对应 API Key" : cfg.getApiKeyRef()) + "）");
            return out;
        }
        long start = System.currentTimeMillis();
        try {
            String content = p.chat("请只回复 OK 两个字，用于测试连接。",
                    "请用最小成本回复 OK。", 32, 15);
            long cost = System.currentTimeMillis() - start;
            out.put("success", true);
            out.put("message", "连接正常");
            out.put("latencyMs", cost);
            out.put("preview", content == null ? "" : (content.length() > 80 ? content.substring(0, 80) : content));
            writeLog("MODEL_TEST", p, true, false, cost, "连接测试", "连接测试", content, null, "admin");
        } catch (Exception e) {
            out.put("success", false);
            out.put("message", "调用失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            writeLog("MODEL_TEST", p, false, false, System.currentTimeMillis() - start,
                    "连接测试", "连接测试", null, e.getMessage(), "admin");
        }
        return out;
    }

    private void writeLog(String taskType, LlmProvider p, boolean success, boolean fallback,
                          long latency, String system, String user, String response,
                          String error, String operator) {
        try {
            AiCallLog l = new AiCallLog();
            l.setTaskType(taskType);
            l.setProvider(p.getProviderName());
            l.setModelName(p.getModelName());
            l.setSuccess(success ? 1 : 0);
            l.setFallbackUsed(fallback ? 1 : 0);
            l.setLatencyMs(latency);
            l.setPromptChars((system == null ? 0 : system.length()) + (user == null ? 0 : user.length()));
            l.setResponseChars(response == null ? 0 : response.length());
            l.setErrorMessage(error == null ? null : (error.length() > 900 ? error.substring(0, 900) : error));
            l.setOperator(operator);
            l.setCreatedAt(LocalDateTime.now());
            callLogMapper.insert(l);
        } catch (Exception e) {
            log.warn("AI 调用日志写入失败", e);
        }
    }
}
