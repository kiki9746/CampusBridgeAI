package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_skills")
public class StudentSkill {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer studentId;
    private String skillName;
    private String skillLevel;
    private LocalDateTime createdAt;
}
