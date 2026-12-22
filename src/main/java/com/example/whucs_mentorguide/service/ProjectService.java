package com.example.whucs_mentorguide.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.dto.ProjectCreateDTO;
import com.example.whucs_mentorguide.entity.Project;

public interface ProjectService {
    Result<?> list(Integer pageNum, Integer pageSize, String status, String projectType, String keyword, String authorization);
    Result<?> getById(Long id);
    Result<?> create(ProjectCreateDTO dto, String authorization);
    Result<?> update(Long id, ProjectCreateDTO dto, String authorization);
    Result<?> delete(Long id, String authorization);
    Result<?> submitAudit(Long id, String authorization);
    Result<?> audit(Long id, String status, String authorization);
    Project requireProject(Long id);
}
