package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.StudentProfile;
import com.example.whucs_mentorguide.service.StudentProfileService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/student")
public class StudentProfileController {

    @Resource
    private StudentProfileService studentProfileService;

    @GetMapping("/profile")
    public Result<?> getProfile(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return studentProfileService.getProfile(authorization);
    }

    @PutMapping("/profile")
    public Result<?> saveOrUpdateProfile(@RequestBody StudentProfile profile,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return studentProfileService.saveOrUpdateProfile(profile, authorization);
    }

    @GetMapping("/skills")
    public Result<?> listSkills(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return studentProfileService.listSkills(authorization);
    }

    @PostMapping("/skills")
    public Result<?> addSkill(@RequestParam String skillName,
                              @RequestParam(required = false) String skillLevel,
                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return studentProfileService.addSkill(skillName, skillLevel, authorization);
    }

    @DeleteMapping("/skills/{id}")
    public Result<?> deleteSkill(@PathVariable Long id,
                                 @RequestHeader(value = "Authorization", required = false) String authorization) {
        return studentProfileService.deleteSkill(id, authorization);
    }
}
