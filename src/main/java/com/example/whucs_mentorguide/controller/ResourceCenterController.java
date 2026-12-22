package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.ResourceCenterService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/resources")
public class ResourceCenterController {

    @Resource private ResourceCenterService resourceCenterService;

    @GetMapping public Result<?> list(@RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return resourceCenterService.list(category, keyword, pageNum, pageSize);
    }
    @GetMapping("/{id}") public Result<?> detail(@PathVariable Long id) { return resourceCenterService.detail(id); }
    @PostMapping public Result<?> create(@RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return resourceCenterService.create(b, a); }
    @PostMapping("/{id}/favorite") public Result<?> favorite(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String a) { return resourceCenterService.favorite(id, a); }
    @GetMapping("/favorites/my") public Result<?> myFavorites(
            @RequestHeader(value = "Authorization", required = false) String a) { return resourceCenterService.myFavorites(a); }
}
