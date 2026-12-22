package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.News;
import com.example.whucs_mentorguide.mapper.NewsMapper;
import com.example.whucs_mentorguide.service.NewsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;

@Service
public class NewsServiceImpl implements NewsService {

    @Resource
    private NewsMapper newsMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Result<?> validateLabel(News news) {
        if (news.getLabel() == null || news.getLabel().isEmpty()) {
            news.setLabel("[]");
        } else {
            try {
                objectMapper.readTree(news.getLabel());
            } catch (Exception e) {
                return Result.error("-1", "标签格式无效，必须是有效的 JSON 数组");
            }
        }
        return null;
    }

    @Override
    public Result<?> insert(News news) {
        try {
            if (news == null) {
                return Result.error("-1", "新闻数据不能为空");
            }
            news.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            Result<?> validation = validateLabel(news);
            if (validation != null) {
                return validation;
            }
            newsMapper.insert(news);
            return Result.success();
        } catch (Exception e) {
            return Result.error("-1", "插入新闻失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> delete(Integer id) {
        try {
            if (id == null) {
                return Result.error("-1", "新闻ID不能为空");
            }
            newsMapper.deleteById(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("-1", "删除新闻失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> update(News news) {
        try {
            if (news == null) {
                return Result.error("-1", "新闻数据不能为空");
            }
            if (news.getId() <= 0) {
                return Result.error("-1", "新闻ID无效");
            }
            News existingNews = newsMapper.selectById(news.getId());
            if (existingNews == null) {
                return Result.error("-1", "要更新的新闻不存在");
            }
            Result<?> validation = validateLabel(news);
            if (validation != null) {
                return validation;
            }
            news.setCreatedAt(existingNews.getCreatedAt());
            int result = newsMapper.updateById(news);
            if (result > 0) {
                return Result.success();
            }
            return Result.error("-1", "更新失败，可能是数据未发生变化");
        } catch (Exception e) {
            return Result.error("-1", "更新新闻失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> getNewsList() {
        try {
            QueryWrapper<News> queryWrapper = new QueryWrapper<>();
            queryWrapper.orderByDesc("created_at");
            List<News> newsList = newsMapper.selectList(queryWrapper);
            return Result.success(newsList);
        } catch (Exception e) {
            return Result.error("-1", "获取新闻列表失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> getNewsByTag(String tag) {
        try {
            QueryWrapper<News> queryWrapper = new QueryWrapper<>();
            queryWrapper.like("label", tag).orderByDesc("created_at");
            List<News> newsList = newsMapper.selectList(queryWrapper);
            return Result.success(newsList);
        } catch (Exception e) {
            return Result.error("-1", "获取新闻列表失败：" + e.getMessage());
        }
    }
}
