package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.ForumPost;

public interface ForumPostService {
    Result<?> getPosts(Integer pageNum, Integer pageSize, Integer categoryId);
    Result<?> createPost(ForumPost post);
    Result<?> getReplies(Integer postId);
    Result<?> likePost(Integer postId);
    Result<?> deletePost(Integer postId);
    Result<?> testGetPosts();
    Result<?> getReplyCount(Integer postId);
}
