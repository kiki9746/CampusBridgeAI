package com.example.whucs_mentorguide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.agent.Agent;
import com.example.whucs_mentorguide.ai.agent.AgentRequest;
import com.example.whucs_mentorguide.ai.agent.AgentResult;
import com.example.whucs_mentorguide.ai.agent.CoordinatorAgent;
import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.ai.gateway.LlmResponse;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.AiChatDTO;
import com.example.whucs_mentorguide.entity.AiAgentConfig;
import com.example.whucs_mentorguide.entity.AiCallLog;
import com.example.whucs_mentorguide.entity.AiConversation;
import com.example.whucs_mentorguide.entity.AiMessage;
import com.example.whucs_mentorguide.entity.AiModelConfig;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.AiCallLogMapper;
import com.example.whucs_mentorguide.mapper.AiConversationMapper;
import com.example.whucs_mentorguide.mapper.AiMessageMapper;
import com.example.whucs_mentorguide.mapper.AiModelConfigMapper;
import com.example.whucs_mentorguide.service.AgentStatsService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** AI 中枢：多 Agent、多模型调度、SSE 流式对话、模型与日志管理 */
@RestController
@RequestMapping("/ai")
public class AiHubController {

    @Resource private List<Agent> agents;
    @Resource private CoordinatorAgent coordinatorAgent;
    @Resource private LlmGateway gateway;
    @Resource private AuthContext authContext;
    @Resource private AiConversationMapper conversationMapper;
    @Resource private AiMessageMapper messageMapper;
    @Resource private AiCallLogMapper callLogMapper;
    @Resource private AiModelConfigMapper modelConfigMapper;
    @Resource private AgentStatsService agentStats;

    /** Agent 清单及其真实工具声明，合并启停状态与真实调用统计 */
    @GetMapping("/agents")
    public Result<?> listAgents() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Agent a : agents) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", a.getName());
            m.put("displayName", a.getDisplayName());
            m.put("description", a.getDescription());
            m.put("tools", a.getTools());
            AiAgentConfig stat = agentStats.get(a.getName());
            m.put("enabled", stat == null ? 1 : (stat.getEnabled() == null ? 1 : stat.getEnabled()));
            m.put("callCount", stat == null || stat.getCallCount() == null ? 0L : stat.getCallCount());
            m.put("lastCalledAt", stat == null ? null : stat.getLastCalledAt());
            out.add(m);
        }
        return Result.success(out);
    }

    @PostMapping("/agents/{name}/run")
    public Result<?> run(@PathVariable String name, @RequestBody AgentRequest req,
                         @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        agentStats.requireEnabled(name);
        fill(req, user);
        for (Agent a : agents) {
            if (a.getName().equals(name)) {
                AgentResult result = a.execute(req);
                agentStats.recordCall(name);
                return Result.success(result);
            }
        }
        throw new BusinessException("404", "未找到该 Agent：" + name);
    }

    /** 总控 Agent 编排：一次提问分发多个专业 Agent */
    @PostMapping("/agents/coordinate")
    public Result<?> coordinate(@RequestBody AgentRequest req,
                                @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        agentStats.requireEnabled("coordinator");
        fill(req, user);
        CoordinatorAgent.CoordinatorResult result = coordinatorAgent.dispatch(req);
        agentStats.recordCall("coordinator");
        // 总控分发的专业 Agent 也计入各自真实调用次数
        if (result.getDispatchedAgents() != null) {
            for (String name : result.getDispatchedAgents()) agentStats.recordCall(name);
        }
        return Result.success(result);
    }

    /** 普通对话（走统一 Gateway，记录会话与消息） */
    @PostMapping("/chat")
    public Result<?> chat(@Valid @RequestBody AiChatDTO dto,
                          @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        AiConversation conv = ensureConversation(dto.getConversationId(), user, dto.getAgent());
        messageMapper.insert(msg(conv.getId(), "user", dto.getQuestion(), null));
        LlmResponse resp = gateway.chat("LEARNING",
                "你是智学桥校园学习助手，回答应具体、可执行，并说明建议仅供参考。",
                dto.getQuestion(), user.getUsername());
        messageMapper.insert(msg(conv.getId(), "assistant", resp.getContent(), resp.getProvider()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("conversationId", conv.getId());
        m.put("content", resp.getContent());
        m.put("provider", resp.getProvider());
        m.put("model", resp.getModel());
        m.put("fallbackUsed", resp.isFallbackUsed());
        m.put("latencyMs", resp.getLatencyMs());
        return Result.success(m);
    }

    /** SSE 流式对话：网关结果分块推送，保持原项目 SSE 技术基础 */
    @GetMapping("/chat/stream")
    public SseEmitter stream(@RequestParam String question,
                             @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        SseEmitter emitter = new SseEmitter(60_000L);
        new Thread(() -> {
            try {
                LlmResponse resp = gateway.chat("LEARNING",
                        "你是智学桥校园学习助手，回答应具体、可执行，并说明建议仅供参考。",
                        question, user.getUsername());
                String content = resp.getContent();
                int size = 24;
                for (int i = 0; i < content.length(); i += size) {
                    emitter.send(SseEmitter.event().data(content.substring(i, Math.min(i + size, content.length()))));
                }
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("provider", resp.getProvider());
                meta.put("model", resp.getModel());
                meta.put("fallbackUsed", resp.isFallbackUsed());
                emitter.send(SseEmitter.event().name("done").data(meta));
                emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        }, "ai-sse").start();
        return emitter;
    }

    @GetMapping("/conversations")
    public Result<?> conversations(@RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        return Result.success(conversationMapper.selectList(new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, user.getId()).orderByDesc(AiConversation::getCreatedAt)));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<?> messages(@PathVariable Long id,
                              @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        AiConversation c = conversationMapper.selectById(id);
        if (c == null || !c.getUserId().equals(user.getId().longValue())) {
            throw new BusinessException("403", "无权查看该会话");
        }
        return Result.success(messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, id).orderByAsc(AiMessage::getCreatedAt)));
    }

    /** 模型状态：只返回是否配置，绝不返回密钥明文 */
    @GetMapping("/models/status")
    public Result<?> models() { return Result.success(gateway.status()); }

    @PutMapping("/models/{id}/toggle")
    public Result<?> toggle(@PathVariable Long id,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        AiModelConfig c = modelConfigMapper.selectById(id);
        if (c == null) throw new BusinessException("404", "模型配置不存在");
        c.setEnabled(c.getEnabled() != null && c.getEnabled() == 1 ? 0 : 1);
        modelConfigMapper.updateById(c);
        return Result.success(gateway.status());
    }

    @GetMapping("/logs")
    public Result<?> logs(@RequestParam(defaultValue = "50") int limit,
                          @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        return Result.success(callLogMapper.selectList(new LambdaQueryWrapper<AiCallLog>()
                .orderByDesc(AiCallLog::getCreatedAt).last("LIMIT " + Math.min(limit, 200))));
    }

    private void fill(AgentRequest req, User user) {
        req.setUserId(user.getId());
        req.setUsername(user.getUsername());
        if (req.getQuestion() == null) req.setQuestion("");
    }

    private AiConversation ensureConversation(Long id, User user, String agent) {
        if (id != null) {
            AiConversation c = conversationMapper.selectById(id);
            if (c != null && c.getUserId().equals(user.getId().longValue())) return c;
        }
        AiConversation c = new AiConversation();
        c.setUserId(user.getId().longValue());
        c.setAgentName(agent == null ? "chat" : agent);
        c.setTitle("AI 学习对话");
        c.setCreatedAt(LocalDateTime.now());
        conversationMapper.insert(c);
        return c;
    }

    private AiMessage msg(Long convId, String role, String content, String sources) {
        AiMessage m = new AiMessage();
        m.setConversationId(convId);
        m.setRole(role);
        m.setContent(content);
        m.setSources(sources);
        m.setCreatedAt(LocalDateTime.now());
        return m;
    }
}
