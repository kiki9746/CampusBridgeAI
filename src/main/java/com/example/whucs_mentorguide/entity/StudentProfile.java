package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_profiles")
public class StudentProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer userId;
    private String college;
    private String major;
    private String grade;
    private String researchInterests;
    private String learningGoals;
    private String introduction;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
