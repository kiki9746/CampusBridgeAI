package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import com.example.whucs_mentorguide.entity.Teacher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 导师匹配 Agent：硬条件过滤 → 五维评分 → AI 解释。工具：导师查询、学生画像、匹配算法 */
@Component
public class TeacherMatchAgent extends AbstractAgent {

    @Override public String getName() { return "teacher-match"; }
    @Override public String getDisplayName() { return "导师匹配 Agent"; }
    @Override public String getDescription() { return "依据学生画像与导师研究方向做硬条件过滤和五维评分，并解释推荐理由与能力差距"; }
    @Override public List<String> getTools() {
        return List.of("StudentProfileTool", "StudentSkillTool", "TeacherSearchTool", "MatchScorer");
    }

    @Override
    public AgentResult execute(AgentRequest req) {
        AgentResult r = base(req);
        MatchScorer.StudentContext ctx = tools.studentContext(req.getUserId());
        String keyword = req.param("keyword", "");
        int limit = req.intParam("limit", 8);
        List<Map<String, Object>> cands = new ArrayList<>();
        for (Teacher t : tools.teachers(keyword, limit)) {
            MatchScorer.ScoreDetail s = tools.getScorer().teacherScore(t, ctx);
            cands.add(cand(t.getId(), t.getName() + " · " + (t.getDepartment() == null ? "" : t.getDepartment()),
                    s.getTotal(), "TEACHER", s.getBreakdown()
                            + "；研究方向=" + trunc(t.getResearchArea())));
        }
        cands.sort(Comparator.comparingDouble((Map<String, Object> m) -> ((Number) m.get("score")).doubleValue()).reversed());
        r.setCandidates(cands);
        String user = "学生画像：" + ctx.describe() + "\n\n" +
                "【真实候选导师（按匹配得分排序，共 " + cands.size() + " 条）】\n" +
                buildPrompt("请解释为什么前几位导师与该学生匹配，指出仍欠缺的能力，并给出下一步操作建议。", cands);
        ask(r, "TEACHER_MATCH", system("TEACHER_MATCH", "你是校园导师双选辅助助手。"), user, req.getUsername());
        r.setSuggestions(List.of("打开导师详情查看指导偏好", "收藏感兴趣的导师", "提交联系意向"));
        return r;
    }

    private String trunc(String s) {
        if (s == null) return "未填写";
        return s.length() > 60 ? s.substring(0, 60) + "…" : s;
    }
}
