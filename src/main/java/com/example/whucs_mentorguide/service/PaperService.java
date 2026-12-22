package com.example.whucs_mentorguide.service;

import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Paper;

public interface PaperService {
    Result<?> findAllPapers();
    Result<?> insert(Paper paper);
    Result<?> delete(Integer id);
    Result<?> findPage(Integer pageNum, Integer pageSize);
    Result<?> findByTeacherName(String teacherName);
    Result<?> findByTitle(String title);
    Result<?> findByAuthor(String author);
    Result<?> findByYear(String year);
    Result<?> findById(Integer id);
    Result<?> getUrl(Integer id);
}
