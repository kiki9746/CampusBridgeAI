package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

import java.util.Map;

public interface CollaborationService {
    Result<?> myTeams(String auth);
    Result<?> create(Map<String, Object> body, String auth);
    Result<?> members(Long teamId, String auth);
    Result<?> invite(Long teamId, Map<String, Object> body, String auth);
    Result<?> apply(Long teamId, String auth);
    Result<?> reviewMember(Long teamId, Long memberId, Map<String, Object> body, String auth);
    Result<?> tasks(Long teamId, String auth);
    Result<?> createTask(Long teamId, Map<String, Object> body, String auth);
    Result<?> updateTaskStatus(Long taskId, Map<String, Object> body, String auth);
}
