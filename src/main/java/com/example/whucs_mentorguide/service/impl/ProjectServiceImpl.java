package com.example.whucs_mentorguide.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ProjectCreateDTO;
import com.example.whucs_mentorguide.entity.Project;
import com.example.whucs_mentorguide.entity.ProjectSkill;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.ProjectMapper;
import com.example.whucs_mentorguide.mapper.ProjectSkillMapper;
import com.example.whucs_mentorguide.service.ProjectService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

@Service
public class ProjectServiceImpl implements ProjectService {

    @Resource
    private ProjectMapper projectMapper;
    @Resource
    private ProjectSkillMapper projectSkillMapper;
    @Resource
    private AuthContext authContext;

    private static final String[] SPLIT_REGEX = {"、", ",", "，", ";", "；", "/"};

    @Override
    public Result<?> list(Integer pageNum, Integer pageSize, String status, String projectType,
                          String keyword, String authorization) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isBlank(status)) {
            wrapper.eq(Project::getStatus, "PUBLISHED");
        } else {
            wrapper.eq(Project::getStatus, status);
        }
        if (StrUtil.isNotBlank(projectType)) {
            wrapper.eq(Project::getProjectType, projectType);
        }
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(Project::getTitle, keyword)
                    .or().like(Project::getDescription, keyword)
                    .or().like(Project::getRequiredSkills, keyword));
        }
        wrapper.orderByDesc(Project::getCreatedAt);
        return Result.success(projectMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    @Override
    public Result<?> getById(Long id) {
        return Result.success(requireProject(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> create(ProjectCreateDTO dto, String authorization) {
        User user = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        Integer teacherId = "ADMIN".equals(user.getRole()) && dto.getTeacherId() != null
                ? dto.getTeacherId() : user.getTeacherId();
        if (teacherId == null) {
            throw new BusinessException("400", "当前账号未绑定教师资料，无法发布项目");
        }

        Project project = new Project();
        applyDto(project, dto);
        project.setTeacherId(teacherId);
        // 教师角色已通过认证，发布即公开；管理员可通过 audit 接口下架或重审
        project.setStatus("PUBLISHED");
        projectMapper.insert(project);
        saveSkills(project.getId(), dto.getRequiredSkills());
        return Result.success(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> update(Long id, ProjectCreateDTO dto, String authorization) {
        User user = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        Project project = requireProject(id);
        checkOwner(user, project);
        applyDto(project, dto);
        projectMapper.updateById(project);
        projectSkillMapper.delete(new LambdaQueryWrapper<ProjectSkill>().eq(ProjectSkill::getProjectId, id));
        saveSkills(id, dto.getRequiredSkills());
        return Result.success(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> delete(Long id, String authorization) {
        User user = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        Project project = requireProject(id);
        checkOwner(user, project);
        projectMapper.deleteById(id);
        projectSkillMapper.delete(new LambdaQueryWrapper<ProjectSkill>().eq(ProjectSkill::getProjectId, id));
        return Result.success();
    }

    @Override
    public Result<?> submitAudit(Long id, String authorization) {
        User user = authContext.requireRole(authorization, "TEACHER", "ADMIN");
        Project project = requireProject(id);
        checkOwner(user, project);
        project.setStatus("PENDING");
        projectMapper.updateById(project);
        return Result.success();
    }

    @Override
    public Result<?> audit(Long id, String status, String authorization) {
        authContext.requireRole(authorization, "ADMIN");
        if (!Arrays.asList("PENDING", "PUBLISHED", "CLOSED", "REJECTED").contains(status)) {
            throw new BusinessException("400", "无效的项目状态");
        }
        Project project = requireProject(id);
        project.setStatus(status);
        projectMapper.updateById(project);
        return Result.success();
    }

    @Override
    public Project requireProject(Long id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException("404", "项目不存在");
        }
        return project;
    }

    private void checkOwner(User user, Project project) {
        if ("ADMIN".equals(user.getRole())) {
            return;
        }
        if (!project.getTeacherId().equals(user.getTeacherId())) {
            throw new BusinessException("403", "只能管理本人发布的项目");
        }
    }

    private void applyDto(Project project, ProjectCreateDTO dto) {
        project.setTitle(dto.getTitle().trim());
        project.setProjectType(dto.getProjectType().trim());
        project.setDescription(dto.getDescription());
        project.setRequiredSkills(dto.getRequiredSkills());
        project.setRecruitCount(dto.getRecruitCount());
        project.setWeeklyHours(dto.getWeeklyHours() == null ? 5 : dto.getWeeklyHours());
        if (StrUtil.isNotBlank(dto.getStartDate())) {
            project.setStartDate(LocalDate.parse(dto.getStartDate().trim()));
        }
        if (StrUtil.isNotBlank(dto.getDeadline())) {
            String text = dto.getDeadline().trim();
            project.setDeadline(text.length() == 10
                    ? LocalDateTime.parse(text + " 23:59:59", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    : LocalDateTime.parse(text.replace('T', ' '), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
    }

    private void saveSkills(Long projectId, String requiredSkills) {
        if (StrUtil.isBlank(requiredSkills)) {
            return;
        }
        String text = requiredSkills;
        for (String sep : SPLIT_REGEX) {
            text = text.replace(sep, "|");
        }
        for (String item : text.split("\\|")) {
            String skill = item.trim();
            if (skill.isEmpty()) {
                continue;
            }
            ProjectSkill ps = new ProjectSkill();
            ps.setProjectId(projectId);
            ps.setSkillName(skill);
            ps.setRequiredLevel("熟悉");
            projectSkillMapper.insert(ps);
        }
    }
}
