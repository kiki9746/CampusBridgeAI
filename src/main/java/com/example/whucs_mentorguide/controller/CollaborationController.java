package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.CollaborationService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/teams")
public class CollaborationController {

    @Resource private CollaborationService collaborationService;

    @GetMapping("/my") public Result<?> my(@RequestHeader(value = "Authorization", required = false) String a) {
        return collaborationService.myTeams(a);
    }
    @PostMapping public Result<?> create(@RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.create(b, a); }
    @GetMapping("/{id}/members") public Result<?> members(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.members(id, a); }
    @PostMapping("/{id}/invite") public Result<?> invite(@PathVariable Long id, @RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.invite(id, b, a); }
    @PostMapping("/{id}/apply") public Result<?> apply(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.apply(id, a); }
    @PutMapping("/{id}/members/{memberId}") public Result<?> review(@PathVariable Long id, @PathVariable Long memberId,
            @RequestBody Map<String, Object> b, @RequestHeader(value = "Authorization", required = false) String a) {
        return collaborationService.reviewMember(id, memberId, b, a);
    }
    @GetMapping("/{id}/tasks") public Result<?> tasks(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.tasks(id, a); }
    @PostMapping("/{id}/tasks") public Result<?> createTask(@PathVariable Long id, @RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.createTask(id, b, a); }
    @PutMapping("/tasks/{taskId}/status") public Result<?> status(@PathVariable Long taskId, @RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return collaborationService.updateTaskStatus(taskId, b, a); }
}
