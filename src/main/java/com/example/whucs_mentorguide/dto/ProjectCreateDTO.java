package com.example.whucs_mentorguide.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProjectCreateDTO {
    @NotBlank(message = "项目名称不能为空")
    private String title;
    @NotBlank(message = "项目类型不能为空")
    private String projectType;
    private String description;
    private String requiredSkills;
    @NotNull(message = "招募人数不能为空")
    @Min(value = 1, message = "招募人数至少为 1")
    private Integer recruitCount;
    private Integer weeklyHours;
    private String startDate;
    private String deadline;
    private Integer teacherId;
}
