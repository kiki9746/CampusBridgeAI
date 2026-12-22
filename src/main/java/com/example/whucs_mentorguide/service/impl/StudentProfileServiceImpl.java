package com.example.whucs_mentorguide.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.StudentProfile;
import com.example.whucs_mentorguide.entity.StudentSkill;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.StudentProfileMapper;
import com.example.whucs_mentorguide.mapper.StudentSkillMapper;
import com.example.whucs_mentorguide.service.StudentProfileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StudentProfileServiceImpl implements StudentProfileService {

    @Resource
    private StudentProfileMapper profileMapper;
    @Resource
    private StudentSkillMapper skillMapper;
    @Resource
    private AuthContext authContext;

    @Override
    public Result<?> getProfile(String authorization) {
        User user = authContext.requireUser(authorization);
        return Result.success(profileMapper.selectOne(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getUserId, user.getId()).last("LIMIT 1")));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> saveOrUpdateProfile(StudentProfile profile, String authorization) {
        User user = authContext.requireUser(authorization);
        StudentProfile existing = profileMapper.selectOne(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getUserId, user.getId()).last("LIMIT 1"));
        if (existing == null) {
            existing = new StudentProfile();
            existing.setUserId(user.getId());
            existing.setCreatedAt(LocalDateTime.now());
        }
        existing.setCollege(profile.getCollege());
        existing.setMajor(profile.getMajor());
        existing.setGrade(profile.getGrade());
        existing.setResearchInterests(profile.getResearchInterests());
        existing.setLearningGoals(profile.getLearningGoals());
        existing.setIntroduction(profile.getIntroduction());
        existing.setUpdatedAt(LocalDateTime.now());
        if (existing.getId() == null) {
            profileMapper.insert(existing);
        } else {
            profileMapper.updateById(existing);
        }
        return Result.success(existing);
    }

    @Override
    public Result<?> listSkills(String authorization) {
        User user = authContext.requireUser(authorization);
        List<StudentSkill> skills = skillMapper.selectList(new LambdaQueryWrapper<StudentSkill>()
                .eq(StudentSkill::getStudentId, user.getId())
                .orderByDesc(StudentSkill::getCreatedAt));
        return Result.success(skills);
    }

    @Override
    public Result<?> addSkill(String skillName, String skillLevel, String authorization) {
        User user = authContext.requireUser(authorization);
        if (StrUtil.isBlank(skillName)) {
            throw new BusinessException("400", "技能名称不能为空");
        }
        StudentSkill skill = new StudentSkill();
        skill.setStudentId(user.getId());
        skill.setSkillName(skillName.trim());
        skill.setSkillLevel(StrUtil.blankToDefault(skillLevel, "入门"));
        skill.setCreatedAt(LocalDateTime.now());
        skillMapper.insert(skill);
        return Result.success(skill);
    }

    @Override
    public Result<?> deleteSkill(Long id, String authorization) {
        User user = authContext.requireUser(authorization);
        StudentSkill skill = skillMapper.selectById(id);
        if (skill == null || !skill.getStudentId().equals(user.getId())) {
            throw new BusinessException("404", "技能记录不存在或无权删除");
        }
        skillMapper.deleteById(id);
        return Result.success();
    }
}
