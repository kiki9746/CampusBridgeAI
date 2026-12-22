package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Evaluation;
import jakarta.servlet.http.HttpServletRequest;

public interface EvaluationService {
    Result<?> insert(Evaluation evaluation, HttpServletRequest request);
    Result<?> findByID(Integer id);
    Result<?> findAllEvaluations();
    Result<?> findRecentEvaluations();
    Result<?> findByTeacherId(Integer teacherId);
    Result<?> delete(Integer id, String userId);
    Result<?> canEvaluate(Integer teacherId, HttpServletRequest request);
}
