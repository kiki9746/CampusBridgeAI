package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Paper;
import com.example.whucs_mentorguide.mapper.PaperMapper;
import com.example.whucs_mentorguide.service.PaperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PaperServiceImpl implements PaperService {

    @Autowired
    private PaperMapper paperMapper;

    @Override
    public Result<?> findAllPapers() {
        try {
            List<Paper> papers = paperMapper.selectList(Wrappers.emptyWrapper());
            return Result.success(papers);
        } catch (Exception e) {
            return Result.error("-1", "查询所有论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> insert(Paper paper) {
        try {
            if (paper == null) {
                return Result.error("-1", "论文数据不能为空");
            }
            paperMapper.insert(paper);
            return Result.success();
        } catch (Exception e) {
            return Result.error("-1", "插入论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> delete(Integer id) {
        try {
            paperMapper.deleteById(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("-1", "删除论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findPage(Integer pageNum, Integer pageSize) {
        try {
            IPage<Paper> page = new Page<>(pageNum, pageSize);
            return Result.success(paperMapper.selectPage(page, Wrappers.emptyWrapper()));
        } catch (Exception e) {
            return Result.error("-1", "分页查询失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findByTeacherName(String teacherName) {
        try {
            LambdaQueryWrapper<Paper> wrapper = Wrappers.<Paper>lambdaQuery().eq(Paper::getTeacher, teacherName);
            return Result.success(paperMapper.selectList(wrapper));
        } catch (Exception e) {
            return Result.error("-1", "查询论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findByTitle(String title) {
        try {
            LambdaQueryWrapper<Paper> wrapper = Wrappers.<Paper>lambdaQuery().eq(Paper::getTitle, title);
            return Result.success(paperMapper.selectList(wrapper));
        } catch (Exception e) {
            return Result.error("-1", "查询论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findByAuthor(String author) {
        try {
            LambdaQueryWrapper<Paper> wrapper = Wrappers.<Paper>lambdaQuery().eq(Paper::getAuthor, author);
            return Result.success(paperMapper.selectList(wrapper));
        } catch (Exception e) {
            return Result.error("-1", "查询论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findByYear(String year) {
        try {
            LambdaQueryWrapper<Paper> wrapper = Wrappers.<Paper>lambdaQuery().eq(Paper::getYear, year);
            return Result.success(paperMapper.selectList(wrapper));
        } catch (Exception e) {
            return Result.error("-1", "查询论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findById(Integer id) {
        try {
            Paper paper = paperMapper.selectById(id);
            if (paper == null) {
                return Result.error("-1", "未找到指定ID的论文");
            }
            return Result.success(paper);
        } catch (Exception e) {
            return Result.error("-1", "查询论文失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> getUrl(Integer id) {
        try {
            Paper paper = paperMapper.selectById(id);
            if (paper == null) {
                return Result.error("-1", "未找到指定ID的论文");
            }
            return Result.success(paper.getUrl());
        } catch (Exception e) {
            return Result.error("-1", "获取论文URL失败：" + e.getMessage());
        }
    }
}
