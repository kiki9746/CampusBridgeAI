package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.News;

public interface NewsService {
    Result<?> insert(News news);
    Result<?> delete(Integer id);
    Result<?> update(News news);
    Result<?> getNewsList();
    Result<?> getNewsByTag(String tag);
}
