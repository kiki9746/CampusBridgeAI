package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.ForumPost;
import com.example.whucs_mentorguide.mapper.ForumPostMapper;
import com.example.whucs_mentorguide.service.ForumPostService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ForumPostServiceImpl implements ForumPostService {

    private static final Logger log = LoggerFactory.getLogger(ForumPostServiceImpl.class);

    @Resource
    private ForumPostMapper forumPostMapper;

    @Override
    public Result<?> getPosts(Integer pageNum, Integer pageSize, Integer categoryId) {
        try {
            LambdaQueryWrapper<ForumPost> wrapper = new LambdaQueryWrapper<>();
            if (categoryId != null) {
                wrapper.eq(ForumPost::getCategoryId, categoryId);
            }
            wrapper.isNull(ForumPost::getParentId);
            wrapper.orderByDesc(ForumPost::getCreatedAt);

            Page<ForumPost> page = new Page<>(pageNum, pageSize);
            Page<ForumPost> postPage = forumPostMapper.selectPage(page, wrapper);

            for (ForumPost post : postPage.getRecords()) {
                LambdaQueryWrapper<ForumPost> replyWrapper = new LambdaQueryWrapper<>();
                replyWrapper.eq(ForumPost::getParentId, post.getPostId());
                Long replyCount = forumPostMapper.selectCount(replyWrapper);
                post.setReplyCount(replyCount.intValue());
            }
            return Result.success(postPage);
        } catch (Exception e) {
            log.error("获取帖子列表时发生错误", e);
            return Result.error("-1", "获取帖子列表失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> createPost(ForumPost post) {
        try {
            if (post == null || post.getTitle() == null || post.getTitle().trim().isEmpty()) {
                return Result.error("-1", "帖子标题不能为空");
            }
            LocalDateTime now = LocalDateTime.now();
            post.setCreatedAt(now);
            post.setUpdatedAt(now);
            post.setLikeCount(0);
            post.setReplyCount(0);

            forumPostMapper.insert(post);

            if (post.getParentId() != null) {
                forumPostMapper.incrementReplyCount(post.getParentId());
            }
            return Result.success();
        } catch (Exception e) {
            log.error("创建帖子时发生错误", e);
            return Result.error("-1", "创建帖子失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> getReplies(Integer postId) {
        try {
            List<ForumPost> replies = forumPostMapper.findRepliesByParentId(postId);
            return Result.success(replies);
        } catch (Exception e) {
            log.error("获取回复列表时发生错误", e);
            return Result.error("-1", "获取回复列表失败");
        }
    }

    @Override
    public Result<?> likePost(Integer postId) {
        try {
            ForumPost post = forumPostMapper.selectById(postId);
            if (post == null) {
                return Result.error("-1", "帖子不存在");
            }
            forumPostMapper.incrementLikeCount(postId);
            return Result.success();
        } catch (Exception e) {
            log.error("点赞帖子时发生错误", e);
            return Result.error("-1", "点赞失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deletePost(Integer postId) {
        try {
            ForumPost post = forumPostMapper.selectById(postId);
            if (post == null) {
                return Result.error("-1", "帖子不存在");
            }
            if (post.getParentId() != null) {
                forumPostMapper.decrementReplyCount(post.getParentId());
            }
            forumPostMapper.deleteById(postId);
            return Result.success();
        } catch (Exception e) {
            log.error("删除帖子时发生错误", e);
            return Result.error("-1", "删除失败");
        }
    }

    @Override
    public Result<?> testGetPosts() {
        try {
            List<ForumPost> posts = forumPostMapper.selectList(null);
            return Result.success(posts);
        } catch (Exception e) {
            log.error("测试查询失败", e);
            return Result.error("-1", "测试查询失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> getReplyCount(Integer postId) {
        try {
            LambdaQueryWrapper<ForumPost> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ForumPost::getParentId, postId);
            Long replyCount = forumPostMapper.selectCount(wrapper);
            return Result.success(replyCount);
        } catch (Exception e) {
            log.error("获取回复数时发生错误", e);
            return Result.error("-1", "获取回复数失败");
        }
    }
}
