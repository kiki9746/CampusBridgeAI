package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.News;
import com.example.whucs_mentorguide.service.NewsService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/news")
public class NewsController {

    @Resource
    private NewsService newsService;

    @PostMapping("/insert")
    public Result<?> insert(@RequestBody News news) {
        return newsService.insert(news);
    }

    @DeleteMapping("/deleteNews/{id}")
    public Result<?> delete(@PathVariable Integer id) {
        return newsService.delete(id);
    }

    @PostMapping("/update")
    public Result<?> update(@RequestBody News news) {
        return newsService.update(news);
    }

    @GetMapping("/getNewsList")
    public Result<?> getNewsList() {
        return newsService.getNewsList();
    }

    @GetMapping("/getNewsByTag/{tag}")
    public Result<?> getNewsByTag(@PathVariable String tag) {
        return newsService.getNewsByTag(tag);
    }
}
