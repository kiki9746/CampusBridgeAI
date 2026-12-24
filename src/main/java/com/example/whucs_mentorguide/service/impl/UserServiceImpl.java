package com.example.whucs_mentorguide.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.mapper.UserMapper;
import com.example.whucs_mentorguide.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;

    @Override
    public Result<?> save(User user) {
        if (user.getPassword() == null) {
            user.setPassword("123456");
        }
        userMapper.insert(user);
        return Result.success();
    }

    @Override
    public Result<?> update(User user) {
        if (user.getAvatar() == null) {
            user.setAvatar("../photos/default.jpg");
        }
        userMapper.updateById(user);
        return Result.success();
    }

    @Override
    public Result<?> findPage(Integer pageNum, Integer pageSize, String search) {
        LambdaQueryWrapper<User> wrapper = Wrappers.<User>lambdaQuery();
        if (StrUtil.isNotBlank(search)) {
            wrapper.like(User::getNickname, search);
        }
        Page<User> userPage = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return Result.success(userPage);
    }

    @Override
    public Result<?> findById(Integer id) {
        return Result.success(userMapper.selectById(id));
    }

    @Override
    public Result<?> delete(Integer id) {
        userMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<?> login(User user) {
        if (user == null || StrUtil.isBlank(user.getUsername()) || StrUtil.isBlank(user.getPassword())) {
            return Result.error("-1", "用户名或密码不能为空");
        }
        User res = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, user.getUsername())
                .eq(User::getPassword, user.getPassword()));
        if (res == null) {
            return Result.error("-1", "用户名或密码错误");
        }
        return Result.success(res);
    }

    @Override
    public Result<?> register(User user) {
        if (user == null || StrUtil.isBlank(user.getUsername())) {
            return Result.error("-1", "用户名不能为空");
        }
        User res = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, user.getUsername()));
        if (res != null) {
            return Result.error("-1", "用户名已存在");
        }
        if (user.getPassword() == null) {
            user.setPassword("123456");
        }
        userMapper.insert(user);
        return Result.success();
    }

    @Override
    public Result<?> updateProfile(User user) {
        if (user == null || user.getId() == null) {
            return Result.error("-1", "用户ID不能为空");
        }
        User existingUser = userMapper.selectById(user.getId());
        if (existingUser == null) {
            return Result.error("-1", "用户不存在");
        }

        if (user.getUsername() != null) {
            existingUser.setUsername(user.getUsername());
        }
        if (user.getEmail() != null) {
            existingUser.setEmail(user.getEmail());
        }
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            existingUser.setPassword(user.getPassword());
        }
        if (user.getNickname() != null) {
            existingUser.setNickname(user.getNickname());
        }
        if (user.getAge() != null) {
            existingUser.setAge(user.getAge());
        }
        if (user.getSex() != null) {
            existingUser.setSex(user.getSex());
        }
        if (user.getAddress() != null) {
            existingUser.setAddress(user.getAddress());
        }
        if (user.getBirthday() != null) {
            existingUser.setBirthday(user.getBirthday());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar());
        }

        int result = userMapper.updateById(existingUser);
        if (result > 0) {
            return Result.success(existingUser);
        }
        return Result.error("-1", "更新失败");
    }

    @Override
    public Result<?> getUserInfo(String token) {
        if (StrUtil.isBlank(token)) {
            return Result.error("-1", "未登录或登录已过期");
        }
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, token));
        if (user == null) {
            return Result.error("-1", "用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @Override
    public Result<?> updatePersonImage(User user) {
        if (user == null || user.getId() == null) {
            return Result.error("-1", "用户ID不能为空");
        }
        User existingUser = userMapper.selectById(user.getId());
        if (existingUser == null) {
            return Result.error("-1", "用户不存在");
        }
        existingUser.setPersonImage(user.getPersonImage());
        int result = userMapper.updateById(existingUser);
        if (result > 0) {
            return Result.success();
        }
        return Result.error("-1", "更新失败");
    }

    /**
     * 修改密码：兼容原项目明文密码体系（login 以明文 eq 比对），
     * 因此此处同样以明文校验旧密码、明文保存新密码，避免改密后无法登录。
     * 后续如整体迁移 BCrypt，应同时改造 login 与本方法。
     */
    @Override
    public Result<?> changePassword(String authorization, String oldPassword, String newPassword) {
        if (StrUtil.isBlank(authorization)) {
            return Result.error("-1", "未登录或登录已过期");
        }
        if (StrUtil.isBlank(oldPassword) || StrUtil.isBlank(newPassword)) {
            return Result.error("-1", "原密码和新密码不能为空");
        }
        if (newPassword.length() < 6) {
            return Result.error("-1", "新密码长度不能少于 6 位");
        }
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, authorization.trim()));
        if (user == null) {
            return Result.error("-1", "用户不存在");
        }
        if (!oldPassword.equals(user.getPassword())) {
            return Result.error("-1", "原密码错误");
        }
        user.setPassword(newPassword);
        userMapper.updateById(user);
        return Result.success();
    }
}
