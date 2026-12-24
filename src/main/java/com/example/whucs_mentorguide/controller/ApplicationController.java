package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ApplicationReviewDTO;
import com.example.whucs_mentorguide.dto.ApplicationSubmitDTO;
import com.example.whucs_mentorguide.service.ApplicationService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class ApplicationController {

    @Resource
    private ApplicationService applicationService;

    @PostMapping("/projects/{projectId}/applications")
    public Result<?> submit(@PathVariable Long projectId, @Valid @RequestBody ApplicationSubmitDTO dto,
                            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return applicationService.submit(projectId, dto, authorization);
    }

    @GetMapping("/applications/my")
    public Result<?> myApplications(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return applicationService.myApplications(authorization);
    }

    @GetMapping("/projects/{projectId}/applications")
    public Result<?> projectApplications(@PathVariable Long projectId,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return applicationService.projectApplications(projectId, authorization);
    }

    @PutMapping("/applications/{id}/review")
    public Result<?> review(@PathVariable Long id, @Valid @RequestBody ApplicationReviewDTO dto,
                            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return applicationService.review(id, dto, authorization);
    }

    /** 学生撤回本人待审核的项目申请 */
    @PostMapping("/applications/{id}/withdraw")
    public Result<?> withdraw(@PathVariable Long id,
                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return applicationService.withdraw(id, authorization);
    }
}
