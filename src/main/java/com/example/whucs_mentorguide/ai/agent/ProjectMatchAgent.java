package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import com.example.whucs_mentorguide.entity.Project;
import com.example.whucs_mentorguide.entity.ProjectSkill;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 项目匹配 Agent：硬条件过滤（已发布/未截止）+ 五维评分 + 差距说明。工具：项目查询、技能表、匹配算法 */
@Component
public class ProjectMatchAgent extends AbstractAgent {

    @Override public String getName() { return "project-match"; }
    @Override public String getDisplayName() { return "项目匹配 Agent"; }
    @Override public String getDescription() { return "筛选真实招募项目，按技能/兴趣/时间/背景/难度评分，并生成申请建议"; }
    @Override public List<String> getTools() {
        return List.of("StudentProfileTool", "StudentSkillTool", "ProjectSearchTool", "ProjectSkillTool", "MatchScorer");
    }

    @Override
    public AgentResult execute(AgentRequest req) {
        AgentResult r = base(req);
        MatchScorer.StudentContext ctx = tools.studentContext(req.getUserId());
        String keyword = req.param("keyword", "");
        int limit = req.intParam("limit", 8);
        List<Map<String, Object>> cands = new ArrayList<>();
        for (Project p : tools.projects(keyword, limit)) {
            List<ProjectSkill> skills = tools.projectSkills(p.getId());
            MatchScorer.ScoreDetail s = tools.getScorer().projectScore(p, skills, ctx);
            cands.add(cand(p.getId(), p.getTitle(), s.getTotal(), "PROJECT",
                    s.getBreakdown() + "；类型=" + p.getProjectType()
                            + "；每周=" + (p.getWeeklyHours() == null ? 5 : p.getWeeklyHours()) + "小时"));
        }
        cands.sort(Comparator.comparingDouble((Map<String, Object> m) -> ((Number) m.get("score")).doubleValue()).reversed());
        r.setCandidates(cands);
        String user = "学生画像：" + ctx.describe() + "\n\n" +
                "【真实候选项目（已发布且未截止，共 " + cands.size() + " 条）】\n" +
                buildPrompt("请说明匹配理由、学生尚缺的技能，以及申请前应准备什么。", cands);
        ask(r, "PROJECT_MATCH", system("PROJECT_MATCH", "你是校园科研项目与竞赛招募辅助助手。"), user, req.getUsername());
        r.setSuggestions(List.of("查看项目详情与申请条件", "在申请说明中写明已具备技能", "提交申请并等待教师审核"));
        return r;
    }
}
