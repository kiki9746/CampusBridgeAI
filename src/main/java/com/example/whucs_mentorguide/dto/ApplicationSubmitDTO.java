package com.example.whucs_mentorguide.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApplicationSubmitDTO {
    @NotBlank(message = "申请说明不能为空")
    private String applicationText;
    private String resumeUrl;
}
