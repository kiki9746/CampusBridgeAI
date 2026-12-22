package com.example.whucs_mentorguide.common;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.UserMapper;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 身份与角色校验上下文。
 * 复用原项目约定：前端 request.js 在 Authorization 头携带登录用户名；
 * 后端据此查库取得真实角色与归属，不信任前端传入的角色标识。
 */
@Component
public class AuthContext {

    @Resource
    private UserMapper userMapper;

    public User requireUser(String authorization) {
        if (StrUtil.isBlank(authorization)) {
            throw new BusinessException("401", "请先登录后再操作");
        }
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, authorization.trim()));
        if (user == null) {
            throw new BusinessException("401", "登录状态已失效，请重新登录");
        }
        return user;
    }

    public User requireRole(String authorization, String... allowedRoles) {
        User user = requireUser(authorization);
        String role = StrUtil.blankToDefault(user.getRole(), "STUDENT");
        boolean ok = Arrays.asList(allowedRoles).contains(role);
        if (!ok) {
            throw new BusinessException("403", "当前角色无权执行该操作");
        }
        return user;
    }
}
