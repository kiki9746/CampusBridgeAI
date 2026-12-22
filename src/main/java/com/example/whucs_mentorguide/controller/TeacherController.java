package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.TeacherService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/teachers")
public class TeacherController {

    @Resource
    private TeacherService teacherService;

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
