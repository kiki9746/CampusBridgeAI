package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.ai.gateway.LlmGateway;
import com.example.whucs_mentorguide.ai.gateway.LlmResponse;
import com.example.whucs_mentorguide.ai.rag.KeywordExtractor;
import com.example.whucs_mentorguide.ai.rag.TextSplitter;
import com.example.whucs_mentorguide.ai.tools.BusinessTools;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.KnowledgeChunk;
import com.example.whucs_mentorguide.entity.KnowledgeDocument;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.KnowledgeChunkMapper;
import com.example.whucs_mentorguide.mapper.KnowledgeDocumentMapper;
import com.example.whucs_mentorguide.service.KnowledgeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RAG 知识库：上传→提取文本→切分→关键词→入库→检索→带来源回答 */
@Service
public class KnowledgeServiceImpl implements KnowledgeService {

    @Resource private KnowledgeDocumentMapper documentMapper;
    @Resource private KnowledgeChunkMapper chunkMapper;
    @Resource private TextSplitter splitter;
    @Resource private KeywordExtractor extractor;
    @Resource private BusinessTools tools;
    @Resource private LlmGateway gateway;
    @Resource private AuthContext authContext;

    @Override
    public Result<?> list(String category) {
        LambdaQueryWrapper<KnowledgeDocument> w = new LambdaQueryWrapper<>();
        if (category != null && !category.isBlank()) w.eq(KnowledgeDocument::getCategory, category);
        w.orderByDesc(KnowledgeDocument::getCreatedAt);
        return Result.success(documentMapper.selectList(w));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> upload(Map<String, Object> body, String authorization) {
        User user = authContext.requireUser(authorization);
        String title = str(body.get("title"));
        String content = str(body.get("content"));
        if (title.isBlank() || content.isBlank()) throw new BusinessException("400", "标题与文本内容不能为空");
        if (content.length() > 200000) throw new BusinessException("400", "文本内容过长，请分段上传");

        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setTitle(title);
        doc.setFileName(str(body.get("fileName")));
        doc.setFileType("TXT");
        doc.setCategory(str(body.get("category")).isBlank() ? "其他" : str(body.get("category")));
        doc.setUploaderId(user.getId().longValue());
        doc.setStatus("READY");
        doc.setCreatedAt(LocalDateTime.now());
        documentMapper.insert(doc);

        List<String> pieces = splitter.split(content);
        int chars = 0;
        for (int i = 0; i < pieces.size(); i++) {
            KnowledgeChunk c = new KnowledgeChunk();
            c.setDocumentId(doc.getId());
            c.setChunkIndex(i + 1);
            c.setContent(pieces.get(i));
            c.setKeywords(extractor.extract(pieces.get(i)));
            c.setCreatedAt(LocalDateTime.now());
            chunkMapper.insert(c);
            chars += pieces.get(i).length();
        }
        doc.setChunkCount(pieces.size());
        doc.setCharCount(chars);
        documentMapper.updateById(doc);
        return Result.success(doc);
    }

    @Override
    public Result<?> chunks(Long documentId) {
        return Result.success(chunkMapper.selectList(new LambdaQueryWrapper<KnowledgeChunk>()
                .eq(KnowledgeChunk::getDocumentId, documentId).orderByAsc(KnowledgeChunk::getChunkIndex)));
    }

    @Override
    public Result<?> ask(String question) {
        if (question == null || question.isBlank()) throw new BusinessException("400", "问题不能为空");
        List<KnowledgeChunk> chunks = tools.knowledgeChunks(question, 6);
        List<Map<String, Object>> sources = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk c = chunks.get(i);
            KnowledgeDocument d = documentMapper.selectById(c.getDocumentId());
            String title = d == null ? "文档#" + c.getDocumentId() : d.getTitle();
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("documentId", c.getDocumentId());
            s.put("title", title);
            s.put("chunkIndex", c.getChunkIndex());
            s.put("excerpt", c.getContent().length() > 160 ? c.getContent().substring(0, 160) + "…" : c.getContent());
            sources.add(s);
            sb.append("- ").append(title).append(" 片段").append(c.getChunkIndex())
              .append("：").append(c.getContent().substring(0, Math.min(120, c.getContent().length()))).append("\n");
        }
        String user = "问题：" + question + "\n\n【检索到的真实文档片段，共 " + chunks.size() + " 条】\n" + sb
                + "\n请只依据上述片段回答并注明来源；若片段不足以回答，请明确说明。";
        LlmResponse resp = gateway.chat("DOC_QA",
                "TASK=DOC_QA\n你是校园知识库问答助手，必须依据提供的片段作答，不得虚构文档内容。",
                user, "knowledge-ask");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", resp.getContent());
        out.put("sources", sources);
        out.put("provider", resp.getProvider());
        out.put("model", resp.getModel());
        out.put("fallbackUsed", resp.isFallbackUsed());
        return Result.success(out);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> delete(Long documentId, String authorization) {
        authContext.requireRole(authorization, "ADMIN");
        KnowledgeDocument doc = documentMapper.selectById(documentId);
        if (doc == null) throw new BusinessException("404", "知识库文档不存在");
        // 级联删除解析分块，避免残留孤儿数据
        chunkMapper.delete(new LambdaQueryWrapper<KnowledgeChunk>()
                .eq(KnowledgeChunk::getDocumentId, documentId));
        documentMapper.deleteById(documentId);
        return Result.success();
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
