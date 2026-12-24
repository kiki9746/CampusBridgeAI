package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ApplicationReviewDTO;
import com.example.whucs_mentorguide.dto.ApplicationSubmitDTO;

public interface ApplicationService {
    Result<?> submit(Long projectId, ApplicationSubmitDTO dto, String authorization);
    Result<?> myApplications(String authorization);
    Result<?> projectApplications(Long projectId, String authorization);
    Result<?> review(Long applicationId, ApplicationReviewDTO dto, String authorization);
    Result<?> withdraw(Long applicationId, String authorization);
}
