package com.example.whucs_mentorguide.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiChatDTO {
    @NotBlank(message = "提问内容不能为空")
    @Size(max = 2000, message = "提问内容过长")
    private String question;

    private Long conversationId;

    private String agent;
}
