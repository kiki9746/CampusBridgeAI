package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.service.KnowledgeService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeController {

    @Resource private KnowledgeService knowledgeService;

    @GetMapping("/documents")
    public Result<?> list(@RequestParam(required = false) String category) {
        return knowledgeService.list(category);
    }

    @PostMapping("/documents")
    public Result<?> upload(@RequestBody Map<String, Object> body,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        return knowledgeService.upload(body, auth);
    }

    @GetMapping("/documents/{id}/chunks")
    public Result<?> chunks(@PathVariable Long id) { return knowledgeService.chunks(id); }

    @PostMapping("/ask")
    public Result<?> ask(@RequestBody Map<String, String> body) {
        return knowledgeService.ask(body.get("question"));
    }

    /** 管理员删除知识库文档及其全部分块 */
    @DeleteMapping("/documents/{id}")
    public Result<?> delete(@PathVariable Long id,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        return knowledgeService.delete(id, auth);
    }
}
