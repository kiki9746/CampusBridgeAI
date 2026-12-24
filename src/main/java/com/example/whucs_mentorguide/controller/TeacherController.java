package com.example.whucs_mentorguide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Teacher;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.TeacherMapper;
import com.example.whucs_mentorguide.service.TeacherService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/teachers")
public class TeacherController {

    @Resource
    private TeacherService teacherService;
    @Resource private AuthContext authContext;
    @Resource private TeacherMapper teacherMapper;

    /** 教师资料保存：按登录用户的 teacherId 更新本人档案，不改动主键与统计字段 */
    @PutMapping("/profile")
    public Result<?> saveProfile(@RequestBody Map<String, Object> body,
                                 @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireRole(auth, "TEACHER", "ADMIN");
        if (user.getTeacherId() == null) throw new BusinessException("403", "当前账号未绑定教师档案");
        Teacher t = teacherMapper.selectById(user.getTeacherId());
        if (t == null) throw new BusinessException("404", "教师档案不存在");
        if (body.containsKey("name") && str(body.get("name")).isBlank()) throw new BusinessException("400", "教师姓名不能为空");
        if (body.get("name") != null) t.setName(str(body.get("name")));
        if (body.get("title") != null) t.setTitle(str(body.get("title")));
        if (body.get("researchArea") != null) t.setResearchArea(str(body.get("researchArea")));
        if (body.get("department") != null) t.setDepartment(str(body.get("department")));
        if (body.get("rankLevel") != null) t.setRankLevel(str(body.get("rankLevel")));
        if (body.get("profileUrl") != null) t.setProfileUrl(str(body.get("profileUrl")));
        if (body.get("avatar") != null) t.setAvatar(str(body.get("avatar")));
        teacherMapper.updateById(t);
        return Result.success(t);
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }

    @GetMapping("/{id}")
    public Result<?> findById(@PathVariable Integer id) {
        return teacherService.findById(id);
    }

    @GetMapping("/name/{name}")
    public Result<?> findByName(@PathVariable String name) {
        return teacherService.findByName(name);
    }

    @GetMapping("/all")
    public Result<?> findAllTeachers() {
        return teacherService.findAllTeachers();
    }

    @GetMapping("/hot")
    public Result<?> getHotTeachers() {
        return teacherService.getHotTeachers();
    }

    @GetMapping("/search")
    public Result<?> searchTeachers(@RequestParam String keyword) {
        return teacherService.searchTeachers(keyword);
    }

    @GetMapping("/profileUrl/{id}")
    public Result<?> getProfileUrl(@RequestParam int id) {
        return teacherService.getProfileUrl(id);
    }

    @GetMapping("/avatar/{id}")
    public Result<?> getAvatar(@RequestParam int id) {
        return teacherService.getAvatar(id);
    }
}
