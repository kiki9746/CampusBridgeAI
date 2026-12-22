package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.ai.tools.BusinessTools;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 总控 Agent：识别意图 → 拆分任务 → 分发到专业 Agent → 汇总真实结果 */
@Component
public class CoordinatorAgent extends AbstractAgent {

    @Resource private TeacherMatchAgent teacherAgent;
    @Resource private ProjectMatchAgent projectAgent;
    @Resource private LearningAgent learningAgent;
    @Resource private ResourceAgent resourceAgent;
    @Resource private GrowthAgent growthAgent;

    @lombok.Data
    public static class CoordinatorResult {
        private String question;
        private List<String> tasks = new ArrayList<>();
        private List<String> dispatchedAgents = new ArrayList<>();
        private List<AgentResult> results = new ArrayList<>();
        private String summary;
        private String provider;
        private boolean fallbackUsed;
    }

    @Override public String getName() { return "coordinator"; }
    @Override public String getDisplayName() { return "总控 Agent"; }
    @Override public String getDescription() { return "识别意图并分发给多个专业 Agent，汇总数据库真实候选数据形成完整建议"; }
    @Override public List<String> getTools() { return List.of("AgentRouter", "AllBusinessTools"); }

    public CoordinatorResult dispatch(AgentRequest req) {
        CoordinatorResult out = new CoordinatorResult();
        String q = req.getQuestion() == null ? "" : req.getQuestion();
        out.setQuestion(q);
        List<String> picked = route(q);
        out.setDispatchedAgents(new ArrayList<>(picked));
        out.setTasks(Arrays.asList(
                "1. 提取提问中的技能、兴趣与目标关键词",
                "2. 依据真实数据库记录构建学生上下文",
                "3. 分发给 " + picked.size() + " 个专业 Agent 执行工具调用",
                "4. 汇总候选数据与匹配得分",
                "5. 由模型生成解释与下一步建议"));

        Map<String, Agent> all = agentMap();
        List<AgentResult> results = new ArrayList<>();
        for (String name : picked) {
            Agent a = all.get(name);
            if (a != null) results.add(a.execute(req));
        }
        out.setResults(results);

        StringBuilder sb = new StringBuilder();
        int total = 0;
        for (AgentResult ar : results) {
            sb.append("- ").append(ar.getDisplayName()).append(" 返回 ").append(ar.getCandidates().size())
              .append(" 条真实候选，使用工具 ").append(String.join("/", ar.getTools())).append("\n");
            total += ar.getCandidates().size();
        }
        var resp = gateway.chat("REASONING",
                system("REASONING", "你是多智能体总控，负责汇总各 Agent 的真实结果并给出下一步路径。"),
                "用户提问：" + q + "\n\n【各 Agent 真实执行结果，共 " + total + " 条候选】\n" + sb
                        + "\n请给出一段连贯的行动建议，不要虚构任何新数据。",
                req.getUsername());
        out.setSummary(resp.getContent());
        out.setProvider(resp.getProvider());
        out.setFallbackUsed(resp.isFallbackUsed());
        return out;
    }

    @Override
    public AgentResult execute(AgentRequest req) {
        CoordinatorResult d = dispatch(req);
        AgentResult r = base(req);
        List<Map<String, Object>> cands = new ArrayList<>();
        for (AgentResult ar : d.getResults()) cands.addAll(ar.getCandidates());
        r.setCandidates(cands);
        r.setExplanation(d.getSummary());
        r.setProvider(d.getProvider());
        r.setFallbackUsed(d.isFallbackUsed());
        r.setSuggestions(d.getTasks());
        return r;
    }

    private List<String> route(String q) {
        List<String> out = new ArrayList<>();
        if (q.matches("(?s).*(导师|老师|指导|双选|推荐老师).*")) out.add("teacher-match");
        if (q.matches("(?s).*(项目|竞赛|招募|课题|申请|组队).*")) out.add("project-match");
        if (q.matches("(?s).*(资料|文档|知识|文献|怎么学|入门|问答).*")) out.add("learning");
        if (q.matches("(?s).*(资源|笔记|课件|代码|经验).*")) out.add("resource");
        if (q.matches("(?s).*(成长|能力|规划|画像|薄弱|建议).*")) out.add("growth");
        if (out.isEmpty()) { out.add("teacher-match"); out.add("project-match"); }
        return out;
    }

    private Map<String, Agent> agentMap() {
        Map<String, Agent> m = new LinkedHashMap<>();
        m.put("teacher-match", teacherAgent);
        m.put("project-match", projectAgent);
        m.put("learning", learningAgent);
        m.put("resource", resourceAgent);
        m.put("growth", growthAgent);
        return m;
    }
}
