package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.User;

public interface UserService {
    Result<?> save(User user);
    Result<?> update(User user);
    Result<?> findPage(Integer pageNum, Integer pageSize, String search);
    Result<?> findById(Integer id);
    Result<?> delete(Integer id);
    Result<?> login(User user);
    Result<?> register(User user);
    Result<?> updateProfile(User user);
    Result<?> getUserInfo(String token);
    Result<?> updatePersonImage(User user);
    Result<?> changePassword(String authorization, String oldPassword, String newPassword);
}
