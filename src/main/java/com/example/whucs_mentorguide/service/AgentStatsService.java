package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.AiAgentConfig;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.AiAgentConfigMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Agent 启停与调用统计：与真实 Agent 执行路径联动，不编造运行状态 */
@Service
public class AgentStatsService {

    @Resource private AiAgentConfigMapper configMapper;

    /** 记录一次真实调用（仅统计已登记的 Agent） */
    public void recordCall(String name) {
        AiAgentConfig cfg = configMapper.selectById(name);
        if (cfg == null) return;
        cfg.setCallCount((cfg.getCallCount() == null ? 0L : cfg.getCallCount()) + 1);
        cfg.setLastCalledAt(LocalDateTime.now());
        configMapper.updateById(cfg);
    }

    /** 检查 Agent 是否启用；未登记的 Agent 默认放行（兼容历史调用） */
    public void requireEnabled(String name) {
        AiAgentConfig cfg = configMapper.selectById(name);
        if (cfg != null && !Integer.valueOf(1).equals(cfg.getEnabled())) {
            throw new BusinessException("403", "Agent「" + name + "」已被管理员停用");
        }
    }

    public AiAgentConfig get(String name) {
        return configMapper.selectById(name);
    }

    public List<AiAgentConfig> list() {
        return configMapper.selectList(null);
    }

    public Result<?> toggle(String name) {
        AiAgentConfig cfg = configMapper.selectById(name);
        if (cfg == null) throw new BusinessException("404", "Agent 不存在：" + name);
        cfg.setEnabled(Integer.valueOf(1).equals(cfg.getEnabled()) ? 0 : 1);
        configMapper.updateById(cfg);
        return Result.success(cfg);
    }
}
