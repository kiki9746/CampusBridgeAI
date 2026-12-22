package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_call_logs")
public class AiCallLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskType;
    private String provider;
    private String modelName;
    private Integer success;
    private Integer fallbackUsed;
    private Long latencyMs;
    private Integer promptChars;
    private Integer responseChars;
    private String errorMessage;
    private String operator;
    private LocalDateTime createdAt;
}
