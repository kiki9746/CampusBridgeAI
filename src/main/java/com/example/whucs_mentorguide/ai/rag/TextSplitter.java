package com.example.whucs_mentorguide.ai.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** 第一版 RAG 文本切分：按长度切块并保留少量重叠，避免语义被硬截断 */
@Component
public class TextSplitter {

    private static final int CHUNK_SIZE = 320;
    private static final int OVERLAP = 40;

    public List<String> split(String text) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) return out;
        String clean = text.replaceAll("\\r\\n", "\n").replaceAll("[ \\t]+", " ").trim();
        int i = 0;
        while (i < clean.length() && out.size() < 200) {
            int end = Math.min(i + CHUNK_SIZE, clean.length());
            if (end < clean.length()) {
                int cut = clean.lastIndexOf("\n", end);
                if (cut > i + CHUNK_SIZE / 2) end = cut;
            }
            String piece = clean.substring(i, end).trim();
            if (!piece.isEmpty()) out.add(piece);
            if (end >= clean.length()) break;
            i = Math.max(i + 1, end - OVERLAP);
        }
        return out;
    }
}
