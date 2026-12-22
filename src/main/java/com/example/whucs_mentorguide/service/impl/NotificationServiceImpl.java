package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Notification;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.NotificationMapper;
import com.example.whucs_mentorguide.service.NotificationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private AuthContext authContext;

    @Override
    public Result<?> list(String authorization) {
        User user = authContext.requireUser(authorization);
        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, user.getId())
                        .orderByDesc(Notification::getCreatedAt));
        return Result.success(notifications);
    }

    @Override
    public Result<?> markRead(Long id, String authorization) {
        User user = authContext.requireUser(authorization);
        Notification notification = notificationMapper.selectById(id);
        if (notification == null || !notification.getUserId().equals(user.getId())) {
            throw new BusinessException("404", "通知不存在或无权操作");
        }
        notification.setIsRead(1);
        notificationMapper.updateById(notification);
        return Result.success();
    }
}
