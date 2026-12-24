package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

import java.util.Map;

public interface KnowledgeService {
    Result<?> list(String category);
    Result<?> upload(Map<String, Object> body, String authorization);
    Result<?> chunks(Long documentId);
    Result<?> ask(String question);
    Result<?> delete(Long documentId, String authorization);
}
