package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Teacher;
import com.example.whucs_mentorguide.mapper.TeacherMapper;
import com.example.whucs_mentorguide.service.TeacherService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeacherServiceImpl implements TeacherService {

    @Resource
    private TeacherMapper teacherMapper;

    @Override
    public Result<?> findById(Integer id) {
        return Result.success(teacherMapper.selectById(id));
    }

    @Override
    public Result<?> findByName(String name) {
        Teacher teacher = teacherMapper.selectOne(Wrappers.<Teacher>lambdaQuery().eq(Teacher::getName, name));
        return Result.success(teacher);
    }

    @Override
    public Result<?> findAllTeachers() {
        List<Teacher> teachers = teacherMapper.selectList(Wrappers.emptyWrapper());
        return Result.success(teachers);
    }

    @Override
    public Result<?> getHotTeachers() {
        List<Teacher> hotTeachers = teacherMapper.selectList(
                Wrappers.<Teacher>lambdaQuery()
                        .orderByDesc(Teacher::getRecommendcount)
                        .last("LIMIT 5")
        );
        return Result.success(hotTeachers);
    }

    @Override
    public Result<?> searchTeachers(String keyword) {
        List<Teacher> teachers = teacherMapper.selectList(
                Wrappers.<Teacher>lambdaQuery()
                        .like(Teacher::getName, keyword)
                        .last("LIMIT 10")
        );
        return Result.success(teachers);
    }

    @Override
    public Result<?> getProfileUrl(int id) {
        Teacher teacher = teacherMapper.selectById(id);
        if (teacher == null) {
            return Result.error("-1", "教师不存在");
        }
        return Result.success(teacher.getProfileUrl());
    }

    @Override
    public Result<?> getAvatar(int id) {
        Teacher teacher = teacherMapper.selectById(id);
        if (teacher == null) {
            return Result.error("-1", "教师不存在");
        }
        return Result.success(teacher.getAvatar());
    }

    @Override
    public Result<?> incrementRecommendCount(Integer teacherId) {
        Teacher teacher = teacherMapper.selectById(teacherId);
        if (teacher == null) {
            return Result.error("-1", "教师不存在");
        }
        teacher.setRecommendcount(teacher.getRecommendcount() != null ? teacher.getRecommendcount() + 1 : 1);
        teacherMapper.updateById(teacher);
        return Result.success(teacher.getRecommendcount());
    }
}
