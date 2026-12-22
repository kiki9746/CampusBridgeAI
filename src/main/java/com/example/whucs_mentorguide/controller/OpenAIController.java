package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.service.AiService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("deepSeek")
public class OpenAIController {

    @Resource
    private AiService aiService;

    @GetMapping()
    public ModelAndView chat(ModelAndView modelAndView) {
        modelAndView.setViewName("chat");
        return modelAndView;
    }

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody String question) {
        return aiService.chat(question);
    }

    @PostMapping(value = "/recommend", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter recommend(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        return aiService.recommend(request, httpRequest);
    }

    @GetMapping("/recommend/can-use")
    public Map<String, Object> canUseRecommend(HttpServletRequest request) {
        return aiService.canUseRecommend(request);
    }

    @PostMapping("/direction/intro")
    public SseEmitter getDirectionIntro(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        return aiService.getDirectionIntro(request, httpRequest);
    }

    @PostMapping("/check-negative-content")
    public Map<String, Object> checkNegativeContent(@RequestBody Map<String, String> request) {
        return aiService.checkNegativeContent(request);
    }

    @GetMapping("/direction/can-query")
    public Map<String, Object> canQueryDirection(HttpServletRequest request, @RequestParam String directionName) {
        return aiService.canQueryDirection(request, directionName);
    }
}
