package com.example.whucs_mentorguide.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import com.example.whucs_mentorguide.ai.rag.SearchTerms;
import com.example.whucs_mentorguide.entity.GrowthRecord;
import com.example.whucs_mentorguide.entity.KnowledgeChunk;
import com.example.whucs_mentorguide.entity.KnowledgeDocument;
import com.example.whucs_mentorguide.entity.LearningPlan;
import com.example.whucs_mentorguide.entity.LearningRecord;
import com.example.whucs_mentorguide.entity.Project;
import com.example.whucs_mentorguide.entity.ProjectSkill;
import com.example.whucs_mentorguide.entity.ProjectTeam;
import com.example.whucs_mentorguide.entity.Resource;
import com.example.whucs_mentorguide.entity.StudentProfile;
import com.example.whucs_mentorguide.entity.StudentSkill;
import com.example.whucs_mentorguide.entity.Teacher;
import com.example.whucs_mentorguide.mapper.GrowthRecordMapper;
import com.example.whucs_mentorguide.mapper.KnowledgeChunkMapper;
import com.example.whucs_mentorguide.mapper.KnowledgeDocumentMapper;
import com.example.whucs_mentorguide.mapper.LearningPlanMapper;
import com.example.whucs_mentorguide.mapper.LearningRecordMapper;
import com.example.whucs_mentorguide.mapper.ProjectMapper;
import com.example.whucs_mentorguide.mapper.ProjectSkillMapper;
import com.example.whucs_mentorguide.mapper.ProjectTeamMapper;
import com.example.whucs_mentorguide.mapper.ResourceMapper;
import com.example.whucs_mentorguide.mapper.StudentProfileMapper;
import com.example.whucs_mentorguide.mapper.StudentSkillMapper;
import com.example.whucs_mentorguide.mapper.TeacherMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Agent 可调用的真实业务工具集合。
 * 每个方法都直接查询本地 MySQL，保证多 Agent 的"工具调用"是真实执行而非聊天伪装。
 */
@Component
public class BusinessTools {

    @jakarta.annotation.Resource private StudentProfileMapper studentProfileMapper;
    @jakarta.annotation.Resource private StudentSkillMapper studentSkillMapper;
    @jakarta.annotation.Resource private TeacherMapper teacherMapper;
    @jakarta.annotation.Resource private ProjectMapper projectMapper;
    @jakarta.annotation.Resource private ProjectSkillMapper projectSkillMapper;
    @jakarta.annotation.Resource private ResourceMapper resourceMapper;
    @jakarta.annotation.Resource private KnowledgeChunkMapper knowledgeChunkMapper;
    @jakarta.annotation.Resource private KnowledgeDocumentMapper knowledgeDocumentMapper;
    @jakarta.annotation.Resource private GrowthRecordMapper growthRecordMapper;
    @jakarta.annotation.Resource private LearningRecordMapper learningRecordMapper;
    @jakarta.annotation.Resource private LearningPlanMapper learningPlanMapper;
    @jakarta.annotation.Resource private ProjectTeamMapper projectTeamMapper;
    @jakarta.annotation.Resource private MatchScorer scorer;
    @jakarta.annotation.Resource private SearchTerms searchTerms;

    public MatchScorer.StudentContext studentContext(Integer userId) {
        if (userId == null) return scorer.buildContext(null, null);
        StudentProfile p = studentProfileMapper.selectOne(
                new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId).last("LIMIT 1"));
        List<StudentSkill> skills = studentSkillMapper.selectList(
                new LambdaQueryWrapper<StudentSkill>().eq(StudentSkill::getStudentId, userId));
        return scorer.buildContext(p, skills);
    }

    /** 硬条件：导师记录有效（有姓名与研究方向） */
    public List<Teacher> teachers(String keyword, int limit) {
        LambdaQueryWrapper<Teacher> w = new LambdaQueryWrapper<Teacher>()
                .isNotNull(Teacher::getName).ne(Teacher::getName, "");
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(Teacher::getResearchArea, keyword)
                    .or().like(Teacher::getName, keyword)
                    .or().like(Teacher::getDepartment, keyword));
        }
        w.last("LIMIT " + Math.min(Math.max(limit, 1), 50));
        return teacherMapper.selectList(w);
    }

    /** 硬条件：项目已发布、截止时间未过、仍有招募名额概念 */
    public List<Project> projects(String keyword, int limit) {
        LambdaQueryWrapper<Project> w = new LambdaQueryWrapper<Project>()
                .eq(Project::getStatus, "PUBLISHED")
                .and(x -> x.isNull(Project::getDeadline).or().gt(Project::getDeadline, LocalDateTime.now()));
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(Project::getTitle, keyword)
                    .or().like(Project::getDescription, keyword)
                    .or().like(Project::getRequiredSkills, keyword));
        }
        w.orderByDesc(Project::getCreatedAt).last("LIMIT " + Math.min(Math.max(limit, 1), 50));
        return projectMapper.selectList(w);
    }

    public List<ProjectSkill> projectSkills(Long projectId) {
        return projectSkillMapper.selectList(
                new LambdaQueryWrapper<ProjectSkill>().eq(ProjectSkill::getProjectId, projectId));
    }

    public List<Resource> resources(String keyword, int limit) {
        LambdaQueryWrapper<Resource> w = new LambdaQueryWrapper<Resource>()
                .eq(Resource::getStatus, "APPROVED");
        if (keyword != null && !keyword.isBlank()) {
            List<String> terms = searchTerms.of(keyword);
            if (terms.isEmpty()) return new ArrayList<>();
            w.and(x -> {
                for (int i = 0; i < terms.size(); i++) {
                    String t = terms.get(i);
                    if (i == 0) x.like(Resource::getTitle, t);
                    else x.or().like(Resource::getTitle, t);
                    x.or().like(Resource::getDescription, t);
                    x.or().like(Resource::getAiSummary, t);
                }
            });
        }
        w.orderByDesc(Resource::getViewCount).last("LIMIT " + Math.min(Math.max(limit, 1), 50));
        return resourceMapper.selectList(w);
    }

    /** RAG 第一版：MySQL 关键词检索（content + keywords 双字段） */
    public List<KnowledgeChunk> knowledgeChunks(String keyword, int limit) {
        if (keyword == null || keyword.isBlank()) return new ArrayList<>();
        List<String> terms = searchTerms.of(keyword);
        if (terms.isEmpty()) return new ArrayList<>();
        LambdaQueryWrapper<KnowledgeChunk> w = new LambdaQueryWrapper<>();
        boolean first = true;
        for (String term : terms) {
            if (first) { w.like(KnowledgeChunk::getKeywords, term); first = false; }
            else w.or().like(KnowledgeChunk::getKeywords, term);
            w.or().like(KnowledgeChunk::getContent, term);
        }
        w.last("LIMIT " + Math.min(Math.max(limit, 1), 20));
        return knowledgeChunkMapper.selectList(w);
    }

    public KnowledgeDocument document(Long id) { return knowledgeDocumentMapper.selectById(id); }

    public List<GrowthRecord> growthRecords(Integer userId) {
        return growthRecordMapper.selectList(new LambdaQueryWrapper<GrowthRecord>()
                .eq(GrowthRecord::getUserId, userId).orderByDesc(GrowthRecord::getHappenedAt));
    }

    public List<LearningRecord> learningRecords(Integer userId) {
        return learningRecordMapper.selectList(new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getUserId, userId).orderByDesc(LearningRecord::getHappenedAt));
    }

    public List<LearningPlan> learningPlans(Integer userId) {
        return learningPlanMapper.selectList(new LambdaQueryWrapper<LearningPlan>()
                .eq(LearningPlan::getUserId, userId).orderByDesc(LearningPlan::getCreatedAt));
    }

    public List<ProjectTeam> teams(Integer userId) {
        return projectTeamMapper.selectList(new LambdaQueryWrapper<ProjectTeam>()
                .eq(ProjectTeam::getLeaderId, userId));
    }

    public MatchScorer getScorer() { return scorer; }
}
