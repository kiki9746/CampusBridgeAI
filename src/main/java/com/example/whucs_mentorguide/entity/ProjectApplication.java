package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("project_applications")
public class ProjectApplication {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Integer studentId;
    private String resumeUrl;
    private String applicationText;
    private BigDecimal matchScore;
    private String status;
    private Integer reviewerId;
    private String reviewComment;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;
}
