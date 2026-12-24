package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    @PostMapping
    public Result<?> save(@RequestBody User user) {
        return userService.save(user);
    }

    @PutMapping
    public Result<?> update(@RequestBody User user) {
        return userService.update(user);
    }

    @GetMapping
    public Result<?> findPage(@RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize,
                              @RequestParam(defaultValue = "") String search) {
        return userService.findPage(pageNum, pageSize, search);
    }

    @GetMapping("/{id}")
    public Result<?> findById(@PathVariable Integer id) {
        return userService.findById(id);
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Integer id) {
        return userService.delete(id);
    }

    @PostMapping("/login")
    public Result<?> login(@RequestBody User user) {
        return userService.login(user);
    }

    @PostMapping("/register")
    public Result<?> register(@RequestBody User user) {
        return userService.register(user);
    }

    @PostMapping("/update")
    public Result<?> updateProfile(@RequestBody User user) {
        return userService.updateProfile(user);
    }

    @GetMapping("/info")
    public Result<?> getUserInfo(@RequestHeader("Authorization") String token) {
        return userService.getUserInfo(token);
    }

    @PostMapping("/updatePersonImage")
    public Result<?> updatePersonImage(@RequestBody User user) {
        return userService.updatePersonImage(user);
    }

    /** 修改密码：校验旧密码后更新，Authorization 头携带登录用户名 */
    @PostMapping("/change-password")
    public Result<?> changePassword(@RequestBody Map<String, String> body,
                                    @RequestHeader(value = "Authorization", required = false) String authorization) {
        return userService.changePassword(authorization,
                body == null ? null : body.get("oldPassword"),
                body == null ? null : body.get("newPassword"));
    }
}
