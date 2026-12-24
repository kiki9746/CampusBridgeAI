package com.example.whucs_mentorguide.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ApplicationReviewDTO;
import com.example.whucs_mentorguide.dto.ApplicationSubmitDTO;
import com.example.whucs_mentorguide.entity.*;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.*;
import com.example.whucs_mentorguide.service.ApplicationService;
import com.example.whucs_mentorguide.service.ProjectService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    @Resource
    private ProjectApplicationMapper applicationMapper;
    @Resource
    private ProjectMapper projectMapper;
    @Resource
    private ProjectService projectService;
    @Resource
    private StudentSkillMapper studentSkillMapper;
    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private AuthContext authContext;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> submit(Long projectId, ApplicationSubmitDTO dto, String authorization) {
        User user = authContext.requireRole(authorization, "STUDENT");
        Project project = projectService.requireProject(projectId);
        if (!"PUBLISHED".equals(project.getStatus())) {
            throw new BusinessException("400", "该项目当前不在招募状态");
        }
        if (project.getDeadline() != null && LocalDateTime.now().isAfter(project.getDeadline())) {
            throw new BusinessException("400", "该项目申请已截止");
        }
        Long approved = applicationMapper.selectCount(new LambdaQueryWrapper<ProjectApplication>()
                .eq(ProjectApplication::getProjectId, projectId)
                .eq(ProjectApplication::getStatus, "APPROVED"));
        if (approved >= project.getRecruitCount()) {
            throw new BusinessException("400", "该项目招募名额已满");
        }
        Long exists = applicationMapper.selectCount(new LambdaQueryWrapper<ProjectApplication>()
                .eq(ProjectApplication::getProjectId, projectId)
                .eq(ProjectApplication::getStudentId, user.getId()));
        if (exists > 0) {
            throw new BusinessException("409", "您已申请过该项目，请勿重复提交");
        }

        ProjectApplication application = new ProjectApplication();
        application.setProjectId(projectId);
        application.setStudentId(user.getId());
        application.setResumeUrl(dto.getResumeUrl());
        application.setApplicationText(dto.getApplicationText().trim());
        application.setMatchScore(calcMatchScore(project, user.getId()));
        application.setStatus("PENDING");
        applicationMapper.insert(application);

        notifyTeacher(project, user, "收到新的项目申请",
                user.getNickname() + " 申请加入「" + project.getTitle() + "」，请及时审核。", application.getId());
        return Result.success(application);
    }

    @Override
    public Result<?> myApplications(String authorization) {
        User user = authContext.requireUser(authorization);
        List<ProjectApplication> applications = applicationMapper.selectList(
                new LambdaQueryWrapper<ProjectApplication>()
                        .eq(ProjectApplication::getStudentId, user.getId())
                        .orderByDesc(ProjectApplication::getCreatedAt));
        return Result.success(applications);
    }

    @Override
    public Result<?> projectApplications(Long projectId, String authorization) {
        User user = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        Project project = projectService.requireProject(projectId);
        if (!"ADMIN".equals(user.getRole()) && !project.getTeacherId().equals(user.getTeacherId())) {
            throw new BusinessException("403", "只能查看本人项目的申请");
        }
        List<ProjectApplication> applications = applicationMapper.selectList(
                new LambdaQueryWrapper<ProjectApplication>()
                        .eq(ProjectApplication::getProjectId, projectId)
                        .orderByDesc(ProjectApplication::getCreatedAt));
        return Result.success(applications);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> review(Long applicationId, ApplicationReviewDTO dto, String authorization) {
        User reviewer = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        String status = dto.getStatus();
        if (!Arrays.asList("APPROVED", "REJECTED").contains(status)) {
            throw new BusinessException("400", "审核结果只能是 APPROVED 或 REJECTED");
        }
        ProjectApplication application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BusinessException("404", "申请记录不存在");
        }
        if (!"PENDING".equals(application.getStatus())) {
            throw new BusinessException("400", "该申请已处理，不能重复审核");
        }
        Project project = projectService.requireProject(application.getProjectId());
        if (!"ADMIN".equals(reviewer.getRole()) && !project.getTeacherId().equals(reviewer.getTeacherId())) {
            throw new BusinessException("403", "只能审核本人项目的申请");
        }
        if ("APPROVED".equals(status)) {
            Long approved = applicationMapper.selectCount(new LambdaQueryWrapper<ProjectApplication>()
                    .eq(ProjectApplication::getProjectId, project.getId())
                    .eq(ProjectApplication::getStatus, "APPROVED"));
            if (approved >= project.getRecruitCount()) {
                throw new BusinessException("400", "项目招募名额已满，无法通过新申请");
            }
        }

        application.setStatus(status);
        application.setReviewComment(dto.getReviewComment());
        application.setReviewerId(reviewer.getId());
        application.setReviewedAt(LocalDateTime.now());
        applicationMapper.updateById(application);

        User student = userMapper.selectById(application.getStudentId());
        Notification notice = new Notification();
        notice.setUserId(application.getStudentId());
        notice.setNotificationType("APPLICATION");
        notice.setRelatedId(application.getId());
        notice.setTitle("APPROVED".equals(status) ? "项目申请已通过" : "项目申请未通过");
        notice.setContent("「" + project.getTitle() + "」申请审核结果：" +
                ("APPROVED".equals(status) ? "已通过" : "未通过") +
                (StrUtil.isNotBlank(dto.getReviewComment()) ? "，" + dto.getReviewComment() : ""));
        notice.setIsRead(0);
        notificationMapper.insert(notice);
        if ("APPROVED".equals(status) && student != null) {
            notifyTeacher(project, student, "项目成员录取确认",
                    student.getNickname() + " 已录取至「" + project.getTitle() + "」。", application.getId());
        }
        return Result.success(application);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> withdraw(Long applicationId, String authorization) {
        User user = authContext.requireRole(authorization, "STUDENT");
        ProjectApplication application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BusinessException("404", "申请记录不存在");
        }
        if (!user.getId().equals(application.getStudentId())) {
            throw new BusinessException("403", "只能撤回本人的项目申请");
        }
        if (!"PENDING".equals(application.getStatus())) {
            throw new BusinessException("400", "只有待审核的申请可以撤回");
        }
        application.setStatus("WITHDRAWN");
        application.setReviewedAt(LocalDateTime.now());
        applicationMapper.updateById(application);
        return Result.success(application);
    }

    private void notifyTeacher(Project project, User student, String title, String content, Long relatedId) {
        User teacher = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getTeacherId, project.getTeacherId()).last("LIMIT 1"));
        if (teacher == null) {
            return;
        }
        Notification notice = new Notification();
        notice.setUserId(teacher.getId());
        notice.setTitle(title);
        notice.setContent(content);
        notice.setNotificationType("APPLICATION");
        notice.setRelatedId(relatedId);
        notice.setIsRead(0);
        notificationMapper.insert(notice);
    }

    /** 基于真实学生技能与项目技能要求的本地可解释匹配算法（非 AI 自由推荐） */
    private BigDecimal calcMatchScore(Project project, Integer studentId) {
        if (StrUtil.isBlank(project.getRequiredSkills())) {
            return new BigDecimal("60.00");
        }
        List<String> studentSkills = studentSkillMapper.selectList(
                        new LambdaQueryWrapper<StudentSkill>().eq(StudentSkill::getStudentId, studentId))
                .stream().map(StudentSkill::getSkillName).collect(Collectors.toList());
        String text = project.getRequiredSkills();
        for (String sep : new String[]{"、", ",", "，", ";", "；", "/"}) {
            text = text.replace(sep, "|");
        }
        List<String> required = Arrays.stream(text.split("\\|"))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
        if (required.isEmpty()) {
            return new BigDecimal("60.00");
        }
        int hit = 0;
        for (String req : required) {
            if (studentSkills.stream().anyMatch(s -> s.contains(req) || req.contains(s))) {
                hit++;
            }
        }
        double score = 50.0 + 50.0 * hit / required.size();
        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }
}
