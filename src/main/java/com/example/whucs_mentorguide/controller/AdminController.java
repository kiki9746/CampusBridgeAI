package com.example.whucs_mentorguide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.AiCallLog;
import com.example.whucs_mentorguide.entity.Project;
import com.example.whucs_mentorguide.entity.Resource;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.AiCallLogMapper;
import com.example.whucs_mentorguide.mapper.KnowledgeDocumentMapper;
import com.example.whucs_mentorguide.mapper.NotificationMapper;
import com.example.whucs_mentorguide.mapper.ProjectApplicationMapper;
import com.example.whucs_mentorguide.mapper.ProjectMapper;
import com.example.whucs_mentorguide.mapper.ResourceMapper;
import com.example.whucs_mentorguide.mapper.StudentProfileMapper;
import com.example.whucs_mentorguide.mapper.TeacherMapper;
import com.example.whucs_mentorguide.mapper.UserMapper;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 管理后台：所有接口在后端校验 ADMIN 角色，不依赖前端隐藏按钮 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    @jakarta.annotation.Resource private AuthContext authContext;
    @jakarta.annotation.Resource private LlmGateway gateway;
    @jakarta.annotation.Resource private UserMapper userMapper;
    @jakarta.annotation.Resource private TeacherMapper teacherMapper;
    @jakarta.annotation.Resource private ProjectMapper projectMapper;
    @jakarta.annotation.Resource private ProjectApplicationMapper applicationMapper;
    @jakarta.annotation.Resource private ResourceMapper resourceMapper;
    @jakarta.annotation.Resource private AiCallLogMapper callLogMapper;
    @jakarta.annotation.Resource private StudentProfileMapper profileMapper;
    @jakarta.annotation.Resource private KnowledgeDocumentMapper documentMapper;
    @jakarta.annotation.Resource private NotificationMapper notificationMapper;

    @GetMapping("/stats")
    public Result<?> stats(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("users", userMapper.selectCount(null));
        m.put("teachers", teacherMapper.selectCount(null));
        m.put("projects", projectMapper.selectCount(null));
        m.put("applications", applicationMapper.selectCount(null));
        m.put("resources", resourceMapper.selectCount(null));
        m.put("documents", documentMapper.selectCount(null));
        m.put("studentProfiles", profileMapper.selectCount(null));
        m.put("notifications", notificationMapper.selectCount(null));
        m.put("aiCalls", callLogMapper.selectCount(null));
        m.put("models", gateway.status());
        m.put("recentLogs", callLogMapper.selectList(new LambdaQueryWrapper<AiCallLog>()
                .orderByDesc(AiCallLog::getCreatedAt).last("LIMIT 8")));
        return Result.success(m);
    }

    @GetMapping("/users")
    public Result<?> users(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        List<User> list = userMapper.selectList(new LambdaQueryWrapper<User>().orderByAsc(User::getId));
        // 不返回密码字段
        list.forEach(u -> u.setPassword(null));
        return Result.success(list);
    }

    @PutMapping("/users/{id}/role")
    public Result<?> role(@PathVariable Integer id, @RequestBody Map<String, String> body,
                          @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("404", "用户不存在");
        String role = body.get("role");
        if (!List.of("STUDENT", "TEACHER", "ADMIN").contains(role)) throw new BusinessException("400", "角色不合法");
        u.setRole(role);
        userMapper.updateById(u);
        u.setPassword(null);
        return Result.success(u);
    }

    @PutMapping("/users/{id}/status")
    public Result<?> status(@PathVariable Integer id, @RequestBody Map<String, String> body,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("404", "用户不存在");
        String s = body.get("status");
        if (!List.of("ACTIVE", "DISABLED").contains(s)) throw new BusinessException("400", "状态不合法");
        u.setStatus(s);
        userMapper.updateById(u);
        u.setPassword(null);
        return Result.success(u);
    }

    @GetMapping("/teacher-audits")
    public Result<?> teacherAudits(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        List<User> list = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "TEACHER").orderByAsc(User::getTeacherCertified));
        list.forEach(u -> u.setPassword(null));
        return Result.success(list);
    }

    @PutMapping("/teacher-audits/{id}")
    public Result<?> auditTeacher(@PathVariable Integer id, @RequestBody Map<String, Object> body,
                                  @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("404", "用户不存在");
        int v = Integer.parseInt(String.valueOf(body.get("certified")));
        if (v != 2 && v != 3) throw new BusinessException("400", "审核结果不合法");
        u.setTeacherCertified(v);
        userMapper.updateById(u);
        u.setPassword(null);
        return Result.success(u);
    }

    @GetMapping("/projects/audits")
    public Result<?> projectAudits(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        return Result.success(projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .eq(Project::getStatus, "PENDING").orderByDesc(Project::getCreatedAt)));
    }

    @PutMapping("/projects/{id}/audit")
    public Result<?> auditProject(@PathVariable Long id, @RequestBody Map<String, String> body,
                                  @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        Project p = projectMapper.selectById(id);
        if (p == null) throw new BusinessException("404", "项目不存在");
        String s = body.get("status");
        if (!List.of("PUBLISHED", "REJECTED").contains(s)) throw new BusinessException("400", "审核结果不合法");
        p.setStatus(s);
        projectMapper.updateById(p);
        return Result.success(p);
    }

    @GetMapping("/resources/audits")
    public Result<?> resourceAudits(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        return Result.success(resourceMapper.selectList(new LambdaQueryWrapper<Resource>()
                .eq(Resource::getStatus, "PENDING").orderByDesc(Resource::getCreatedAt)));
    }

    @PutMapping("/resources/{id}/audit")
    public Result<?> auditResource(@PathVariable Long id, @RequestBody Map<String, String> body,
                                   @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        Resource r = resourceMapper.selectById(id);
        if (r == null) throw new BusinessException("404", "资源不存在");
        String s = body.get("status");
        if (!List.of("APPROVED", "REJECTED").contains(s)) throw new BusinessException("400", "审核结果不合法");
        r.setStatus(s);
        resourceMapper.updateById(r);
        return Result.success(r);
    }

    @GetMapping("/ai/logs")
    public Result<?> aiLogs(@RequestParam(defaultValue = "50") int limit,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        return Result.success(callLogMapper.selectList(new LambdaQueryWrapper<AiCallLog>()
                .orderByDesc(AiCallLog::getCreatedAt).last("LIMIT " + Math.min(limit, 200))));
    }

    @GetMapping("/ai/models")
    public Result<?> models(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        return Result.success(gateway.status());
    }
}
