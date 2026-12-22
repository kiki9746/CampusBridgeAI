package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Evaluation;
import com.example.whucs_mentorguide.service.EvaluationService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/evaluations")
public class EvaluationController {

    @Resource
    private EvaluationService evaluationService;

    @PostMapping("/insert")
    public Result<?> insert(@RequestBody Evaluation evaluation, HttpServletRequest request) {
        return evaluationService.insert(evaluation, request);
    }

    @GetMapping("/item/{id}")
    public Result<?> findByID(@PathVariable Integer id) {
        return evaluationService.findByID(id);
    }

    @GetMapping("/all")
    public Result<?> findAllEvaluations() {
        return evaluationService.findAllEvaluations();
    }

    @GetMapping("/recent")
    public Result<?> findRecentEvaluations() {
        return evaluationService.findRecentEvaluations();
    }

    @GetMapping("/teacher/{teacherId}")
    public Result<?> findByTeacherId(@PathVariable Integer teacherId) {
        return evaluationService.findByTeacherId(teacherId);
    }

    @GetMapping("/delete/{id}/{userId}")
    public Result<?> delete(@PathVariable Integer id, @PathVariable String userId) {
        return evaluationService.delete(id, userId);
    }

    @GetMapping("/can-evaluate/{teacherId}")
    public Result<?> canEvaluate(@PathVariable Integer teacherId, HttpServletRequest request) {
        return evaluationService.canEvaluate(teacherId, request);
    }
}
