package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ProjectCreateDTO;
import com.example.whucs_mentorguide.service.ProjectService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/projects")
public class ProjectController {

    @Resource
    private ProjectService projectService;

    @GetMapping
    public Result<?> list(@RequestParam(defaultValue = "1") Integer pageNum,
                          @RequestParam(defaultValue = "10") Integer pageSize,
                          @RequestParam(required = false) String status,
                          @RequestParam(required = false) String projectType,
                          @RequestParam(required = false) String keyword,
                          @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.list(pageNum, pageSize, status, projectType, keyword, authorization);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        return projectService.getById(id);
    }

    @PostMapping
    public Result<?> create(@Valid @RequestBody ProjectCreateDTO dto,
                            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.create(dto, authorization);
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @Valid @RequestBody ProjectCreateDTO dto,
                            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.update(id, dto, authorization);
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id,
                            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.delete(id, authorization);
    }

    @PostMapping("/{id}/submit")
    public Result<?> submitAudit(@PathVariable Long id,
                                 @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.submitAudit(id, authorization);
    }

    @PutMapping("/{id}/audit")
    public Result<?> audit(@PathVariable Long id, @RequestParam String status,
                           @RequestHeader(value = "Authorization", required = false) String authorization) {
        return projectService.audit(id, status, authorization);
    }
}
