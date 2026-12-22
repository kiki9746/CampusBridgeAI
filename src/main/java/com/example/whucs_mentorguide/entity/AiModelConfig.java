package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_model_configs")
public class AiModelConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String provider;
    private String modelName;
    private String displayName;
    private String baseUrl;
    private String apiKeyRef;
    private String taskTypes;
    private Integer enabled;
    private Integer priority;
    private Integer maxTokens;
    private Integer timeoutSeconds;
    private LocalDateTime createdAt;
}
