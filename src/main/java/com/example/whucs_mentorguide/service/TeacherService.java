package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;

public interface TeacherService {
    Result<?> findById(Integer id);
    Result<?> findByName(String name);
    Result<?> findAllTeachers();
    Result<?> getHotTeachers();
    Result<?> searchTeachers(String keyword);
    Result<?> getProfileUrl(int id);
    Result<?> getAvatar(int id);
    Result<?> incrementRecommendCount(Integer teacherId);
}
