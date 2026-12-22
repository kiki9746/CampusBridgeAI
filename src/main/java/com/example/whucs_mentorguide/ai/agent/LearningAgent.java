package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.entity.KnowledgeChunk;
import com.example.whucs_mentorguide.entity.KnowledgeDocument;
import com.example.whucs_mentorguide.entity.LearningPlan;
import com.example.whucs_mentorguide.entity.LearningRecord;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 学习辅导 Agent：检索知识库分块与学习记录，生成带来源的答复或学习计划。工具：文档检索、学习计划服务 */
@Component
public class LearningAgent extends AbstractAgent {

    @Override public String getName() { return "learning"; }
    @Override public String getDisplayName() { return "学习辅导 Agent"; }
    @Override public String getDescription() { return "基于校园知识库文档分块检索与学习记录，回答专业问题并生成阶段学习计划"; }
    @Override public List<String> getTools() {
        return List.of("KnowledgeRetrieverTool", "LearningPlanTool", "LearningRecordTool");
    }

    @Override
    public AgentResult execute(AgentRequest req) {
        AgentResult r = base(req);
        String keyword = req.param("keyword", req.getQuestion() == null ? "" : req.getQuestion());
        List<KnowledgeChunk> chunks = tools.knowledgeChunks(keyword, 6);
        List<Map<String, Object>> cands = new ArrayList<>();
        StringBuilder sources = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk c = chunks.get(i);
            KnowledgeDocument d = tools.document(c.getDocumentId());
            String title = d == null ? "文档#" + c.getDocumentId() : d.getTitle();
            cands.add(cand(c.getId(), title + " · 片段" + c.getChunkIndex(),
                    100 - i * 5.0, "KNOWLEDGE", "来源=" + title + "；内容=" + trunc(c.getContent())));
            sources.append(title).append("（片段").append(c.getChunkIndex()).append("）；");
        }
        r.setCandidates(cands);
        List<LearningPlan> plans = req.getUserId() == null ? List.of() : tools.learningPlans(req.getUserId());
        List<LearningRecord> records = req.getUserId() == null ? List.of() : tools.learningRecords(req.getUserId());
        String user = "提问：" + (req.getQuestion() == null ? keyword : req.getQuestion()) + "\n"
                + "已有学习计划数：" + plans.size() + "；已有学习记录数：" + records.size() + "\n\n"
                + "【检索到的真实文档片段，共 " + cands.size() + " 条】\n"
                + buildPrompt("请依据上述片段回答问题，注明来源；若无相关内容请明确说明知识库暂无该资料。", cands);
        ask(r, "DOC_QA", system("DOC_QA", "你是校园学习助手，回答须依据知识库片段并标注来源。"), user, req.getUsername());
        r.getSuggestions().add("依据回答生成学习计划");
        r.getSuggestions().add("在资源中心查找配套资料");
        return r;
    }

    private String trunc(String s) { return s == null ? "" : (s.length() > 90 ? s.substring(0, 90) + "…" : s); }
}
