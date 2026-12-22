package com.example.whucs_mentorguide.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

public interface AiService {
    SseEmitter chat(String question);
    SseEmitter recommend(Map<String, Object> request, HttpServletRequest httpRequest);
    Map<String, Object> canUseRecommend(HttpServletRequest request);
    SseEmitter getDirectionIntro(Map<String, String> request, HttpServletRequest httpRequest);
    Map<String, Object> checkNegativeContent(Map<String, String> request);
    Map<String, Object> canQueryDirection(HttpServletRequest request, String directionName);
}
