package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resources")
public class Resource {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String description;
    private String category;
    private String fileUrl;
    private String suitableMajor;
    private String difficulty;
    private String aiSummary;
    private Long uploaderId;
    private Integer viewCount;
    private String status;
    private LocalDateTime createdAt;
}
