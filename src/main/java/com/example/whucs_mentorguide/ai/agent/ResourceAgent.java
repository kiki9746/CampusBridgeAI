package com.example.whucs_mentorguide.ai.agent;

import com.example.whucs_mentorguide.entity.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 资源检索 Agent：按关键词检索已审核资源并给出使用顺序建议。工具：资源搜索、资源标签 */
@Component
public class ResourceAgent extends AbstractAgent {

    @Override public String getName() { return "resource"; }
    @Override public String getDisplayName() { return "资源检索 Agent"; }
    @Override public String getDescription() { return "检索课程笔记、竞赛经验、科研指南、项目代码等真实资源并规划学习顺序"; }
    @Override public List<String> getTools() { return List.of("ResourceSearchTool", "ResourceTagTool"); }

    @Override
    public AgentResult execute(AgentRequest req) {
        AgentResult r = base(req);
        String keyword = req.param("keyword", req.getQuestion() == null ? "" : req.getQuestion());
        List<Resource> list = tools.resources(keyword, 8);
        List<Map<String, Object>> cands = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Resource x = list.get(i);
            cands.add(cand(x.getId(), x.getTitle(), 100 - i * 4.0, "RESOURCE",
                    "分类=" + x.getCategory() + "；难度=" + x.getDifficulty()
                            + "；适用=" + trunc(x.getSuitableMajor())));
        }
        r.setCandidates(cands);
        String user = "检索关键词：" + keyword + "\n\n【检索到的真实资源，共 " + cands.size() + " 条】\n" +
                buildPrompt("请按由易到难的顺序说明推荐理由，并指出每份资源适合的阶段。", cands);
        ask(r, "SUMMARY", system("SUMMARY", "你是校园学习资源导航助手。"), user, req.getUsername());
        r.setSuggestions(List.of("打开资源详情", "收藏需要的资料", "配合学习计划按顺序学习"));
        return r;
    }

    private String trunc(String s) { return s == null ? "" : (s.length() > 50 ? s.substring(0, 50) + "…" : s); }
}
