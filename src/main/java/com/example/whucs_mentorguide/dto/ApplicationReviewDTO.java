package com.example.whucs_mentorguide.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApplicationReviewDTO {
    @NotBlank(message = "审核结果不能为空")
    private String status;
    private String reviewComment;
}
