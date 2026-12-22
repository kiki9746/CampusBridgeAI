package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.GrowthService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/growth")
public class GrowthController {

    @Resource private GrowthService growthService;

    @GetMapping("/overview") public Result<?> overview(
            @RequestHeader(value = "Authorization", required = false) String a) { return growthService.overview(a); }
    @PostMapping("/records") public Result<?> add(@RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return growthService.addRecord(b, a); }
    @GetMapping("/plans") public Result<?> plans(
            @RequestHeader(value = "Authorization", required = false) String a) { return growthService.plans(a); }
    @PostMapping("/plans/generate") public Result<?> generate(@RequestBody Map<String, Object> b,
            @RequestHeader(value = "Authorization", required = false) String a) { return growthService.generatePlan(b, a); }
}
