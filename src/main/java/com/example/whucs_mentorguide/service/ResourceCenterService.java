package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

import java.util.Map;

public interface ResourceCenterService {
    Result<?> list(String category, String keyword, int pageNum, int pageSize);
    Result<?> detail(Long id);
    Result<?> create(Map<String, Object> body, String auth);
    Result<?> favorite(Long id, String auth);
    Result<?> myFavorites(String auth);
}
