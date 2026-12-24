package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** Agent 启停与调用统计配置 */
@Data
@TableName("ai_agent_configs")
public class AiAgentConfig {
    @TableId(type = com.baomidou.mybatisplus.annotation.IdType.INPUT)
    private String name;
    private String displayName;
    private Integer enabled;
    private Long callCount;
    private LocalDateTime lastCalledAt;
    private LocalDateTime updatedAt;
}
