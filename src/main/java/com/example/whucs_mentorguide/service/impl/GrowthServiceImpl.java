package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.ai.gateway.LlmResponse;
import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import com.example.whucs_mentorguide.ai.tools.BusinessTools;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.GrowthRecord;
import com.example.whucs_mentorguide.entity.LearningPlan;
import com.example.whucs_mentorguide.entity.LearningRecord;
import com.example.whucs_mentorguide.entity.StudentProfile;
import com.example.whucs_mentorguide.entity.StudentSkill;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.GrowthRecordMapper;
import com.example.whucs_mentorguide.mapper.LearningPlanMapper;
import com.example.whucs_mentorguide.mapper.StudentProfileMapper;
import com.example.whucs_mentorguide.mapper.StudentSkillMapper;
import com.example.whucs_mentorguide.service.GrowthService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GrowthServiceImpl implements GrowthService {

    @Resource private BusinessTools tools;
    @Resource private LlmGateway gateway;
    @Resource private AuthContext authContext;
    @Resource private GrowthRecordMapper growthRecordMapper;
    @Resource private LearningPlanMapper planMapper;
    @Resource private StudentProfileMapper profileMapper;
    @Resource private StudentSkillMapper skillMapper;

    @Override
    public Result<?> overview(String auth) {
        User u = authContext.requireUser(auth);
        MatchScorer.StudentContext ctx = tools.studentContext(u.getId());
        List<GrowthRecord> growth = tools.growthRecords(u.getId());
        List<LearningRecord> records = tools.learningRecords(u.getId());
        List<LearningPlan> plans = tools.learningPlans(u.getId());
        List<StudentSkill> skills = skillMapper.selectList(new LambdaQueryWrapper<StudentSkill>()
                .eq(StudentSkill::getStudentId, u.getId()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("user", u);
        m.put("profile", profileMapper.selectOne(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getUserId, u.getId()).last("LIMIT 1")));
        m.put("skills", skills);
        m.put("context", ctx.describe());
        m.put("growthRecords", growth);
        m.put("learningRecords", records);
        m.put("plans", plans);
        m.put("teams", tools.teams(u.getId()));
        Map<String, Object> stat = new LinkedHashMap<>();
        stat.put("skillCount", skills.size());
        stat.put("growthCount", growth.size());
        stat.put("recordCount", records.size());
        stat.put("planCount", plans.size());
        m.put("stats", stat);
        return Result.success(m);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addRecord(Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        String title = str(body.get("title"));
        if (title.isBlank()) throw new BusinessException("400", "成果标题不能为空");
        GrowthRecord r = new GrowthRecord();
        r.setUserId(u.getId().longValue());
        r.setCategory(str(body.get("category")).isBlank() ? "成果" : str(body.get("category")));
        r.setTitle(title);
        r.setDetail(str(body.get("detail")));
        r.setHappenedAt(LocalDate.now());
        r.setCreatedAt(LocalDateTime.now());
        growthRecordMapper.insert(r);
        return Result.success(r);
    }

    @Override
    public Result<?> plans(String auth) {
        User u = authContext.requireUser(auth);
        return Result.success(tools.learningPlans(u.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> generatePlan(Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        MatchScorer.StudentContext ctx = tools.studentContext(u.getId());
        String goal = str(body.get("goal"));
        if (goal.isBlank()) goal = "提升专业能力并积累科研与竞赛经历";
        List<com.example.whucs_mentorguide.entity.GrowthRecord> growth = tools.growthRecords(u.getId());
        List<com.example.whucs_mentorguide.entity.LearningRecord> records = tools.learningRecords(u.getId());
        StringBuilder sb = new StringBuilder("学生画像：" + ctx.describe() + "\n目标：" + goal + "\n\n【真实成长与学习记录】\n");
        for (var g : growth) sb.append("- ").append(g.getTitle()).append("（").append(g.getCategory()).append("）\n");
        for (var l : records) sb.append("- ").append(l.getTitle()).append("（").append(l.getRecordType()).append("）\n");
        sb.append("\n请依据上述真实记录生成分阶段学习计划，包含每周任务与可检验的产出。");
        LlmResponse resp = gateway.chat("GROWTH",
                "TASK=GROWTH\n你是本科生学习计划助手，计划须与学生已有记录衔接。", sb.toString(), u.getUsername());
        LearningPlan p = new LearningPlan();
        p.setUserId(u.getId().longValue());
        p.setTitle(str(body.get("title")).isBlank() ? "AI 生成的学习计划" : str(body.get("title")));
        p.setGoal(goal);
        p.setStageContent(resp.getContent());
        p.setSource(resp.isFallbackUsed() ? "LOCAL" : "LLM");
        p.setProgress(0);
        p.setCreatedAt(LocalDateTime.now());
        planMapper.insert(p);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("plan", p);
        m.put("provider", resp.getProvider());
        m.put("model", resp.getModel());
        m.put("fallbackUsed", resp.isFallbackUsed());
        return Result.success(m);
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
