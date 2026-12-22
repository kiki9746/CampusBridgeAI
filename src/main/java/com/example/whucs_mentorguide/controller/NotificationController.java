package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.NotificationService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Resource
    private NotificationService notificationService;

    @GetMapping
    public Result<?> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return notificationService.list(authorization);
    }

    @PutMapping("/{id}/read")
    public Result<?> markRead(@PathVariable Long id,
                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        return notificationService.markRead(id, authorization);
    }
}
