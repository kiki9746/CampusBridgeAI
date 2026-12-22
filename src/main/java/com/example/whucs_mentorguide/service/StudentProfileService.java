package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.StudentProfile;

public interface StudentProfileService {
    Result<?> getProfile(String authorization);
    Result<?> saveOrUpdateProfile(StudentProfile profile, String authorization);
    Result<?> listSkills(String authorization);
    Result<?> addSkill(String skillName, String skillLevel, String authorization);
    Result<?> deleteSkill(Long id, String authorization);
}
