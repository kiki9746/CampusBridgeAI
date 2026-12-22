package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

import java.util.Map;

public interface GrowthService {
    Result<?> overview(String auth);
    Result<?> addRecord(Map<String, Object> body, String auth);
    Result<?> plans(String auth);
    Result<?> generatePlan(Map<String, Object> body, String auth);
}
