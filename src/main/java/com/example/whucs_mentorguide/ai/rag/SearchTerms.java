package com.example.whucs_mentorguide.ai.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 第一版 RAG 的中文检索词生成。
 * MySQL 没有中文分词器，若把整句直接 LIKE 会零命中，因此：
 * 1) 先用校园领域词表抽取专业词（优先匹配 keywords 字段）；
 * 2) 再对中文段落做 2-gram 切分，保证能从 content 中召回；
 * 3) 英文/数字词按整体保留。
 */
@Component
public class SearchTerms {

    private static final List<String> DOMAIN = List.of(
            "科研", "导师", "本科生", "研究方向", "文献", "阅读", "笔记", "汇报", "项目",
            "竞赛", "数学建模", "编程", "Python", "数据分析", "论文", "写作", "组队",
            "申请", "审核", "录取", "技能", "课程", "学习计划", "成长", "资源", "知识库",
            "人工智能", "机器学习", "课件", "笔记", "经验", "指南", "双选", "实验室"
    );

    private static final Set<String> STOP = Set.of(
            "如何", "怎么", "什么", "哪些", "请问", "可以", "是否", "我们", "我想", "需要",
            "一下", "关于", "以及", "进行", "相关", "有没", "还有", "这个", "那个", "的时",
            "了解", "知道", "说明", "应该", "怎样", "为啥", "为什"
    );

    public List<String> of(String question) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (question == null || question.isBlank()) return new ArrayList<>();
        String lower = question.toLowerCase(java.util.Locale.ROOT);
        for (String d : DOMAIN) {
            if (lower.contains(d.toLowerCase(java.util.Locale.ROOT))) out.add(d);
        }
        for (String seg : question.split("[^\\u4e00-\\u9fa5A-Za-z0-9]+")) {
            if (seg.isBlank()) continue;
            if (seg.matches("[A-Za-z0-9]+")) {
                if (seg.length() >= 2) out.add(seg.toLowerCase(java.util.Locale.ROOT));
                continue;
            }
            if (seg.length() <= 6) {
                if (!STOP.contains(seg)) out.add(seg);
            } else {
                for (int i = 0; i + 2 <= seg.length() && out.size() < 14; i++) {
                    String g = seg.substring(i, i + 2);
                    if (!STOP.contains(g)) out.add(g);
                }
            }
            if (out.size() >= 14) break;
        }
        List<String> list = new ArrayList<>(out);
        return list.size() > 10 ? list.subList(0, 10) : list;
    }
}
