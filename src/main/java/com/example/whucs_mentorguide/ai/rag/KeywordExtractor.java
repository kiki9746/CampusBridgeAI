package com.example.whucs_mentorguide.ai.rag;

import com.example.whucs_mentorguide.ai.matching.MatchScorer;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

/** 从文本块抽取关键词，写入 knowledge_chunks.keywords 供 MySQL 检索 */
@Component
public class KeywordExtractor {

    @Resource private MatchScorer scorer;

    public String extract(String text) {
        Set<String> words = new LinkedHashSet<>(scorer.extract(text));
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String w : words) {
            if (i++ >= 12) break;
            if (sb.length() > 0) sb.append(",");
            sb.append(w);
        }
        return sb.toString();
    }
}
