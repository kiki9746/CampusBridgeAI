package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import com.example.whucs_mentorguide.entity.GrowthRecord;
import com.example.whucs_mentorguide.entity.LearningRecord;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 成长规划 Agent：聚合真实技能、学习记录与成果，生成发展建议。工具：学生画像、成长记录、学习记录 */
@Component
public class GrowthAgent extends AbstractAgent {

    @Override public String getName() { return "growth"; }
    @Override public String getDisplayName() { return "成长规划 Agent"; }
    @Override public String getDescription() { return "依据学生真实技能、课程与竞赛记录分析薄弱点，给出可执行的发展路径"; }
    @Override public List<String> getTools() {
        return List.of("StudentProfileTool", "GrowthRecordTool", "LearningRecordTool", "LearningPlanTool");
    }

    @Override
    public AgentResult execute(AgentRequest req) {
        AgentResult r = base(req);
        MatchScorer.StudentContext ctx = tools.studentContext(req.getUserId());
        List<GrowthRecord> growth = req.getUserId() == null ? List.of() : tools.growthRecords(req.getUserId());
        List<LearningRecord> records = req.getUserId() == null ? List.of() : tools.learningRecords(req.getUserId());
        List<Map<String, Object>> cands = new ArrayList<>();
        for (GrowthRecord g : growth) {
            cands.add(cand(g.getId(), g.getTitle(), 80.0, "GROWTH", "类别=" + g.getCategory() + "；" + trunc(g.getDetail())));
        }
        for (LearningRecord l : records) {
            cands.add(cand(l.getId(), l.getTitle(), 75.0, "LEARNING", "类型=" + l.getRecordType() + "；成绩=" + l.getScore()));
        }
        r.setCandidates(cands);
        String user = "学生画像：" + ctx.describe() + "\n\n【真实成长与学习记录，共 " + cands.size() + " 条】\n" +
                buildPrompt("请归纳已具备的能力，指出下一阶段最值得补齐的一项，并给出具体可执行的建议。", cands);
        ask(r, "GROWTH", system("GROWTH", "你是本科生学业与科研成长规划助手。"), user, req.getUsername());
        r.setSuggestions(List.of("登记新的学习或竞赛成果", "生成阶段学习计划", "查看匹配的项目机会"));
        return r;
    }

    private String trunc(String s) { return s == null ? "" : (s.length() > 60 ? s.substring(0, 60) + "…" : s); }
}
