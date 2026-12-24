package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 系统配置：键值对，管理员可写入，前端展示用 */
@Data
@TableName("system_settings")
public class SystemSetting {
    @TableId(type = com.baomidou.mybatisplus.annotation.IdType.INPUT)
    private String settingKey;
    private String settingValue;
    private String description;
    private LocalDateTime updatedAt;
}
