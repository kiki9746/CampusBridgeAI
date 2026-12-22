package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.ForumPost;
import com.example.whucs_mentorguide.service.ForumPostService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/forum/posts")
public class ForumPostController {

    @Resource
    private ForumPostService forumPostService;

    @GetMapping
    public Result<?> getPosts(@RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize,
                              @RequestParam(required = false) Integer categoryId) {
        return forumPostService.getPosts(pageNum, pageSize, categoryId);
    }

    @PostMapping
    public Result<?> createPost(@RequestBody ForumPost post) {
        return forumPostService.createPost(post);
    }

    @GetMapping("/replies/{postId}")
    public Result<?> getReplies(@PathVariable Integer postId) {
        return forumPostService.getReplies(postId);
    }

    @PostMapping("/{postId}/like")
    public Result<?> likePost(@PathVariable Integer postId) {
        return forumPostService.likePost(postId);
    }

    @DeleteMapping("/{postId}")
    public Result<?> deletePost(@PathVariable Integer postId) {
        return forumPostService.deletePost(postId);
    }

    @GetMapping("/test")
    public Result<?> testGetPosts() {
        return forumPostService.testGetPosts();
    }

    @GetMapping("/{postId}/reply-count")
    public Result<?> getReplyCount(@PathVariable Integer postId) {
        return forumPostService.getReplyCount(postId);
    }
}
