package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

public interface NotificationService {
    Result<?> list(String authorization);
    Result<?> markRead(Long id, String authorization);
}
