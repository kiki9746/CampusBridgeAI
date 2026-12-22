package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Paper;
import com.example.whucs_mentorguide.service.PaperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/paper")
public class PaperController {

    @Autowired
    private PaperService paperService;

    @GetMapping("/all")
    public Result<?> findAllPapers() {
        return paperService.findAllPapers();
    }

    @PostMapping("/insert")
    public Result<?> insert(@RequestBody Paper paper) {
        return paperService.insert(paper);
    }

    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Integer id) {
        return paperService.delete(id);
    }

    @GetMapping("/page")
    public Result<?> findPage(@RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize) {
        return paperService.findPage(pageNum, pageSize);
    }

    @GetMapping("/teacher/{teacherName}")
    public Result<?> findByTeacherName(@PathVariable String teacherName) {
        return paperService.findByTeacherName(teacherName);
    }

    @GetMapping("/title/{title}")
    public Result<?> findByTitle(@PathVariable String title) {
        return paperService.findByTitle(title);
    }

    @GetMapping("/author/{author}")
    public Result<?> findByAuthor(@PathVariable String author) {
        return paperService.findByAuthor(author);
    }

    @GetMapping("/year/{year}")
    public Result<?> findByYear(@PathVariable String year) {
        return paperService.findByYear(year);
    }

    @GetMapping("/id/{id}")
    public Result<?> findById(@PathVariable Integer id) {
        return paperService.findById(id);
    }

    @GetMapping("/url/{id}")
    public Result<?> getUrl(@PathVariable Integer id) {
        return paperService.getUrl(id);
    }
}
