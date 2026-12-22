package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("project_skills")
public class ProjectSkill {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String skillName;
    private String requiredLevel;
}
