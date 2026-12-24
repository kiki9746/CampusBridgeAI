package com.example.whucs_mentorguide.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.*;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.*;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台扩展接口（阶段 2 前端全站改版所需，全部为新增端点，不改动既有接口与数据库结构）：
 * 1. 学生名录：找队友、教师查看学生资料与匹配
 * 2. 开放团队：团队广场展示招募中的团队
 * 3. 统一收藏：导师 / 项目 / 资源 / 帖子收藏与取消
 * 4. 学习计划维护：手动创建、更新进度、删除
 * 5. 通知批量已读与删除
 * 6. 教师工作台：我的项目、收到的申请、概览统计
 * 7. 管理后台：全量项目 / 资源列表、系统运行信息
 */
@RestController
public class PortalController {

    @jakarta.annotation.Resource private AuthContext authContext;
    @jakarta.annotation.Resource private UserMapper userMapper;
    @jakarta.annotation.Resource private StudentProfileMapper profileMapper;
    @jakarta.annotation.Resource private StudentSkillMapper skillMapper;
    @jakarta.annotation.Resource private TeacherMapper teacherMapper;
    @jakarta.annotation.Resource private ProjectMapper projectMapper;
    @jakarta.annotation.Resource private ProjectApplicationMapper applicationMapper;
    @jakarta.annotation.Resource private ProjectTeamMapper teamMapper;
    @jakarta.annotation.Resource private TeamMemberMapper memberMapper;
    @jakarta.annotation.Resource private ProjectTaskMapper taskMapper;
    @jakarta.annotation.Resource private ResourceMapper resourceMapper;
    @jakarta.annotation.Resource private ResourceTagMapper resourceTagMapper;
    @jakarta.annotation.Resource private ForumPostMapper postMapper;
    @jakarta.annotation.Resource private FavoriteMapper favoriteMapper;
    @jakarta.annotation.Resource private LearningPlanMapper planMapper;
    @jakarta.annotation.Resource private NotificationMapper notificationMapper;
    @jakarta.annotation.Resource private LlmGateway gateway;

    // ============================ 学生名录 ============================

    @GetMapping("/student/directory")
    public Result<?> studentDirectory(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireUser(auth);
        List<StudentProfile> profiles = profileMapper.selectList(
                new LambdaQueryWrapper<StudentProfile>().orderByDesc(StudentProfile::getUpdatedAt));
        List<Map<String, Object>> out = new ArrayList<>();
        for (StudentProfile p : profiles) {
            User u = userMapper.selectById(p.getUserId());
            if (u == null || "DISABLED".equals(u.getStatus())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("avatar", u.getAvatar());
            m.put("college", p.getCollege());
            m.put("major", p.getMajor());
            m.put("grade", p.getGrade());
            m.put("researchInterests", p.getResearchInterests());
            m.put("learningGoals", p.getLearningGoals());
            m.put("introduction", p.getIntroduction());
            m.put("skills", skillMapper.selectList(new LambdaQueryWrapper<StudentSkill>()
                    .eq(StudentSkill::getStudentId, u.getId())));
            out.add(m);
        }
        return Result.success(out);
    }

    // ============================ 开放团队 ============================

    @GetMapping("/teams/open")
    public Result<?> openTeams(@RequestHeader(value = "Authorization", required = false) String auth) {
        User me = authContext.requireUser(auth);
        List<ProjectTeam> teams = teamMapper.selectList(new LambdaQueryWrapper<ProjectTeam>()
                .eq(ProjectTeam::getStatus, "RECRUITING").orderByDesc(ProjectTeam::getCreatedAt));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProjectTeam t : teams) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("description", t.getDescription());
            m.put("projectId", t.getProjectId());
            m.put("status", t.getStatus());
            m.put("maxMembers", t.getMaxMembers());
            m.put("leaderId", t.getLeaderId());
            m.put("createdAt", t.getCreatedAt());
            User leader = t.getLeaderId() == null ? null : userMapper.selectById(t.getLeaderId().intValue());
            m.put("leaderName", leader == null ? "未知" : (StrUtil.isBlank(leader.getNickname()) ? leader.getUsername() : leader.getNickname()));
            StudentProfile lp = t.getLeaderId() == null ? null : profileMapper.selectOne(
                    new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, t.getLeaderId().intValue()).last("LIMIT 1"));
            m.put("leaderMajor", lp == null ? "" : lp.getMajor());
            m.put("memberCount", memberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                    .eq(TeamMember::getTeamId, t.getId()).eq(TeamMember::getJoinStatus, "APPROVED")));
            TeamMember mine = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                    .eq(TeamMember::getTeamId, t.getId()).eq(TeamMember::getUserId, me.getId().longValue()).last("LIMIT 1"));
            m.put("myStatus", mine == null ? "" : mine.getJoinStatus());
            Project p = t.getProjectId() == null ? null : projectMapper.selectById(t.getProjectId());
            m.put("projectTitle", p == null ? "" : p.getTitle());
            out.add(m);
        }
        return Result.success(out);
    }

    // ============================ 统一收藏 ============================

    private static final List<String> FAV_TYPES = List.of("TEACHER", "PROJECT", "RESOURCE", "POST");

    @GetMapping("/favorites/my")
    public Result<?> myFavorites(@RequestParam(required = false) String type,
                                 @RequestHeader(value = "Authorization", required = false) String auth) {
        User me = authContext.requireUser(auth);
        LambdaQueryWrapper<Favorite> w = new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, me.getId().longValue()).orderByDesc(Favorite::getCreatedAt);
        if (StrUtil.isNotBlank(type)) w.eq(Favorite::getTargetType, type.trim().toUpperCase());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Favorite f : favoriteMapper.selectList(w)) {
            Map<String, Object> view = favoriteView(f);
            if (view != null) out.add(view);
        }
        return Result.success(out);
    }

    @PostMapping("/favorites")
    public Result<?> addFavorite(@RequestBody Map<String, Object> body,
                                 @RequestHeader(value = "Authorization", required = false) String auth) {
        User me = authContext.requireUser(auth);
        String type = StrUtil.blankToDefault(str(body.get("targetType")), "").toUpperCase();
        if (!FAV_TYPES.contains(type)) throw new BusinessException("400", "不支持的收藏类型");
        long targetId;
        try {
            targetId = Long.parseLong(str(body.get("targetId")));
        } catch (Exception e) {
            throw new BusinessException("400", "收藏对象不存在");
        }
        if (!targetExists(type, targetId)) throw new BusinessException("404", "收藏对象不存在");
        Favorite exist = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, me.getId().longValue())
                .eq(Favorite::getTargetType, type).eq(Favorite::getTargetId, targetId).last("LIMIT 1"));
        if (exist != null) return Result.success(favoriteView(exist));
        Favorite fav = new Favorite();
        fav.setUserId(me.getId().longValue());
        fav.setTargetType(type);
        fav.setTargetId(targetId);
        fav.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(fav);
        return Result.success(favoriteView(fav));
    }

    @DeleteMapping("/favorites/{id}")
    public Result<?> removeFavorite(@PathVariable Long id,
                                    @RequestHeader(value = "Authorization", required = false) String auth) {
        User me = authContext.requireUser(auth);
        Favorite fav = favoriteMapper.selectById(id);
        if (fav == null || !fav.getUserId().equals(me.getId().longValue())) {
            throw new BusinessException("404", "收藏记录不存在或无权操作");
        }
        favoriteMapper.deleteById(id);
        return Result.success();
    }

    private boolean targetExists(String type, long id) {
        switch (type) {
            case "TEACHER": return teacherMapper.selectById((int) id) != null;
            case "PROJECT": return projectMapper.selectById(id) != null;
            case "RESOURCE": return resourceMapper.selectById(id) != null;
            case "POST": return postMapper.selectById((int) id) != null;
            default: return false;
        }
    }

    private Map<String, Object> favoriteView(Favorite f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("targetType", f.getTargetType());
        m.put("targetId", f.getTargetId());
        m.put("createdAt", f.getCreatedAt());
        switch (f.getTargetType()) {
            case "TEACHER": {
                Teacher t = teacherMapper.selectById(f.getTargetId().intValue());
                if (t == null) return null;
                m.put("title", t.getName());
                m.put("subtitle", StrUtil.blankToDefault(t.getDepartment(), "") + (StrUtil.isBlank(t.getTitle()) ? "" : " · " + t.getTitle()));
                m.put("extra", t.getResearchArea());
                m.put("link", "/teachers/" + t.getId());
                break;
            }
            case "PROJECT": {
                Project p = projectMapper.selectById(f.getTargetId());
                if (p == null) return null;
                m.put("title", p.getTitle());
                m.put("subtitle", p.getProjectType());
                m.put("extra", p.getDescription());
                m.put("link", "/projects/" + p.getId());
                m.put("status", p.getStatus());
                break;
            }
            case "RESOURCE": {
                Resource r = resourceMapper.selectById(f.getTargetId());
                if (r == null) return null;
                m.put("title", r.getTitle());
                m.put("subtitle", r.getCategory());
                m.put("extra", r.getDescription());
                m.put("link", "/resources?id=" + r.getId());
                break;
            }
            case "POST": {
                ForumPost p = postMapper.selectById(f.getTargetId().intValue());
                if (p == null) return null;
                m.put("title", p.getTitle());
                m.put("subtitle", "学术论坛");
                m.put("extra", p.getContent() == null ? "" : (p.getContent().length() > 90 ? p.getContent().substring(0, 90) + "…" : p.getContent()));
                m.put("link", "/forum?post=" + p.getPostId());
                break;
            }
            default:
                return null;
        }
        return m;
    }

    // ============================ 学习计划维护 ============================

    @PostMapping("/growth/plans")
    public Result<?> createPlan(@RequestBody Map<String, Object> body,
                                @RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireUser(auth);
        String title = str(body.get("title"));
        if (title.isBlank()) throw new BusinessException("400", "计划标题不能为空");
        LearningPlan p = new LearningPlan();
        p.setUserId(u.getId().longValue());
        p.setTitle(title);
        p.setGoal(str(body.get("goal")));
        p.setStageContent(str(body.get("stageContent")));
        p.setSource("MANUAL");
        p.setProgress(0);
        p.setCreatedAt(LocalDateTime.now());
        planMapper.insert(p);
        return Result.success(p);
    }

    @PutMapping("/growth/plans/{id}")
    public Result<?> updatePlan(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                @RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireUser(auth);
        LearningPlan p = requireOwnPlan(id, u);
        if (body.get("progress") != null) {
            int v;
            try {
                v = Integer.parseInt(String.valueOf(body.get("progress")));
            } catch (Exception e) {
                throw new BusinessException("400", "进度必须为 0-100 的整数");
            }
            p.setProgress(Math.max(0, Math.min(100, v)));
        }
        if (body.get("title") != null && !str(body.get("title")).isBlank()) p.setTitle(str(body.get("title")));
        if (body.get("goal") != null) p.setGoal(str(body.get("goal")));
        planMapper.updateById(p);
        return Result.success(p);
    }

    @DeleteMapping("/growth/plans/{id}")
    public Result<?> deletePlan(@PathVariable Long id,
                                @RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireUser(auth);
        requireOwnPlan(id, u);
        planMapper.deleteById(id);
        return Result.success();
    }

    private LearningPlan requireOwnPlan(Long id, User u) {
        LearningPlan p = planMapper.selectById(id);
        if (p == null || !p.getUserId().equals(u.getId().longValue())) {
            throw new BusinessException("404", "学习计划不存在或无权操作");
        }
        return p;
    }

    // ============================ 通知批量操作 ============================

    @PutMapping("/notifications/read-all")
    public Result<?> readAll(@RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireUser(auth);
        List<Notification> list = notificationMapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, u.getId()).eq(Notification::getIsRead, 0));
        for (Notification n : list) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
        return Result.success(list.size());
    }

    @DeleteMapping("/notifications/{id}")
    public Result<?> deleteNotification(@PathVariable Long id,
                                        @RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireUser(auth);
        Notification n = notificationMapper.selectById(id);
        if (n == null || !n.getUserId().equals(u.getId())) {
            throw new BusinessException("404", "通知不存在或无权操作");
        }
        notificationMapper.deleteById(id);
        return Result.success();
    }

    // ============================ 教师工作台 ============================

    @GetMapping("/teacher/projects")
    public Result<?> teacherProjects(@RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireRole(auth, "TEACHER", "ADMIN");
        return Result.success(projectViews(myProjects(u)));
    }

    @GetMapping("/teacher/applications")
    public Result<?> teacherApplications(@RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireRole(auth, "TEACHER", "ADMIN");
        List<Project> projects = myProjects(u);
        Map<Long, Project> pm = new LinkedHashMap<>();
        for (Project p : projects) pm.put(p.getId(), p);
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProjectApplication a : applicationsOf(projects)) out.add(applicationView(a, pm.get(a.getProjectId())));
        return Result.success(out);
    }

    @GetMapping("/teacher/overview")
    public Result<?> teacherOverview(@RequestHeader(value = "Authorization", required = false) String auth) {
        User u = authContext.requireRole(auth, "TEACHER", "ADMIN");
        List<Project> projects = myProjects(u);
        Map<Long, Project> pm = new LinkedHashMap<>();
        for (Project p : projects) pm.put(p.getId(), p);
        List<Map<String, Object>> apps = new ArrayList<>();
        for (ProjectApplication a : applicationsOf(projects)) apps.add(applicationView(a, pm.get(a.getProjectId())));

        long published = projects.stream().filter(p -> "PUBLISHED".equals(p.getStatus())).count();
        long pendingProjects = projects.stream().filter(p -> "PENDING".equals(p.getStatus())).count();
        long pendingApps = apps.stream().filter(a -> "PENDING".equals(a.get("status"))).count();
        long approvedApps = apps.stream().filter(a -> "APPROVED".equals(a.get("status"))).count();
        long teamCount = teamMapper.selectCount(new LambdaQueryWrapper<ProjectTeam>().eq(ProjectTeam::getLeaderId, u.getId().longValue()));
        long studentCount = apps.stream().map(a -> String.valueOf(a.get("studentId"))).distinct().count();

        Map<String, Object> stat = new LinkedHashMap<>();
        stat.put("projectCount", projects.size());
        stat.put("publishedCount", published);
        stat.put("pendingProjectCount", pendingProjects);
        stat.put("applicationCount", apps.size());
        stat.put("pendingApplicationCount", pendingApps);
        stat.put("approvedApplicationCount", approvedApps);
        stat.put("teamCount", teamCount);
        stat.put("studentCount", studentCount);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("teacher", u.getTeacherId() == null ? null : teacherMapper.selectById(u.getTeacherId()));
        out.put("projects", projectViews(projects));
        out.put("applications", apps);
        out.put("stats", stat);
        return Result.success(out);
    }

    private List<Project> myProjects(User u) {
        if (u.getTeacherId() == null) return new ArrayList<>();
        return projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .eq(Project::getTeacherId, u.getTeacherId()).orderByDesc(Project::getCreatedAt));
    }

    private List<ProjectApplication> applicationsOf(List<Project> projects) {
        if (projects.isEmpty()) return new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (Project p : projects) ids.add(p.getId());
        return applicationMapper.selectList(new LambdaQueryWrapper<ProjectApplication>()
                .in(ProjectApplication::getProjectId, ids).orderByDesc(ProjectApplication::getCreatedAt));
    }

    private List<Map<String, Object>> projectViews(List<Project> projects) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Project p : projects) {
            Map<String, Object> m = projectView(p);
            Teacher t = teacherMapper.selectById(p.getTeacherId());
            m.put("teacherName", t == null ? "" : t.getName());
            m.put("teacherDepartment", t == null ? "" : t.getDepartment());
            m.put("applicantCount", applicationMapper.selectCount(new LambdaQueryWrapper<ProjectApplication>()
                    .eq(ProjectApplication::getProjectId, p.getId())));
            m.put("approvedCount", applicationMapper.selectCount(new LambdaQueryWrapper<ProjectApplication>()
                    .eq(ProjectApplication::getProjectId, p.getId()).eq(ProjectApplication::getStatus, "APPROVED")));
            out.add(m);
        }
        return out;
    }

    private Map<String, Object> projectView(Project p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("teacherId", p.getTeacherId());
        m.put("title", p.getTitle());
        m.put("projectType", p.getProjectType());
        m.put("description", p.getDescription());
        m.put("requiredSkills", p.getRequiredSkills());
        m.put("recruitCount", p.getRecruitCount());
        m.put("weeklyHours", p.getWeeklyHours());
        m.put("startDate", p.getStartDate());
        m.put("deadline", p.getDeadline());
        m.put("status", p.getStatus());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }

    private Map<String, Object> applicationView(ProjectApplication a, Project project) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("projectId", a.getProjectId());
        m.put("projectTitle", project == null ? "" : project.getTitle());
        m.put("studentId", a.getStudentId());
        m.put("resumeUrl", a.getResumeUrl());
        m.put("applicationText", a.getApplicationText());
        m.put("matchScore", a.getMatchScore());
        m.put("status", a.getStatus());
        m.put("reviewComment", a.getReviewComment());
        m.put("createdAt", a.getCreatedAt());
        m.put("reviewedAt", a.getReviewedAt());
        User s = userMapper.selectById(a.getStudentId());
        m.put("studentName", s == null ? "未知学生" : (StrUtil.isBlank(s.getNickname()) ? s.getUsername() : s.getNickname()));
        m.put("username", s == null ? "" : s.getUsername());
        StudentProfile sp = profileMapper.selectOne(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getUserId, a.getStudentId()).last("LIMIT 1"));
        m.put("college", sp == null ? "" : sp.getCollege());
        m.put("major", sp == null ? "" : sp.getMajor());
        m.put("grade", sp == null ? "" : sp.getGrade());
        m.put("researchInterests", sp == null ? "" : sp.getResearchInterests());
        m.put("introduction", sp == null ? "" : sp.getIntroduction());
        List<String> skillNames = new ArrayList<>();
        for (StudentSkill sk : skillMapper.selectList(new LambdaQueryWrapper<StudentSkill>()
                .eq(StudentSkill::getStudentId, a.getStudentId()))) skillNames.add(sk.getSkillName());
        m.put("skills", skillNames);
        return m;
    }

    // ============================ 管理后台扩展 ============================

    @GetMapping("/admin/projects")
    public Result<?> adminProjects(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<Project>().orderByDesc(Project::getCreatedAt));
        return Result.success(projectViews(projects));
    }

    @GetMapping("/admin/resources")
    public Result<?> adminResources(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        List<Resource> list = resourceMapper.selectList(new LambdaQueryWrapper<Resource>().orderByDesc(Resource::getCreatedAt));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Resource r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("title", r.getTitle());
            m.put("description", r.getDescription());
            m.put("category", r.getCategory());
            m.put("difficulty", r.getDifficulty());
            m.put("suitableMajor", r.getSuitableMajor());
            m.put("status", r.getStatus());
            m.put("viewCount", r.getViewCount());
            m.put("createdAt", r.getCreatedAt());
            User up = r.getUploaderId() == null ? null : userMapper.selectById(r.getUploaderId().intValue());
            m.put("uploaderName", up == null ? "未知" : (StrUtil.isBlank(up.getNickname()) ? up.getUsername() : up.getNickname()));
            List<String> tags = new ArrayList<>();
            for (ResourceTag t : resourceTagMapper.selectList(new LambdaQueryWrapper<ResourceTag>()
                    .eq(ResourceTag::getResourceId, r.getId()))) tags.add(t.getTagName());
            m.put("tags", tags);
            out.add(m);
        }
        return Result.success(out);
    }

    @GetMapping("/admin/system")
    public Result<?> adminSystem(@RequestHeader(value = "Authorization", required = false) String auth) {
        authContext.requireRole(auth, "ADMIN");
        List<Map<String, Object>> models = gateway.status();
        long configured = models.stream().filter(m -> Boolean.TRUE.equals(m.get("keyConfigured"))).count();
        Map<String, Object> db = new LinkedHashMap<>();
        db.put("users", userMapper.selectCount(null));
        db.put("teachers", teacherMapper.selectCount(null));
        db.put("projects", projectMapper.selectCount(null));
        db.put("applications", applicationMapper.selectCount(null));
        db.put("resources", resourceMapper.selectCount(null));
        db.put("teams", teamMapper.selectCount(null));
        db.put("tasks", taskMapper.selectCount(null));
        db.put("favorites", favoriteMapper.selectCount(null));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("appName", "智学桥 CampusBridge AI");
        m.put("tagline", "基于多模型、多智能体的校园学习与科研资源智能匹配平台");
        m.put("javaVersion", System.getProperty("java.version"));
        m.put("osName", System.getProperty("os.name"));
        m.put("osArch", System.getProperty("os.arch"));
        m.put("serverTime", LocalDateTime.now());
        m.put("timezone", java.util.TimeZone.getDefault().getID());
        m.put("database", "MySQL 9.0.1 · mentor_guide");
        m.put("dbCounts", db);
        m.put("models", models);
        m.put("modelCount", models.size());
        m.put("configuredModelCount", configured);
        m.put("fallbackEngine", "LocalRuleProvider（本地规则引擎）");
        return Result.success(m);
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
