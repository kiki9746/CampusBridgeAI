package com.example.whucs_mentorguide.ai.gateway;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地规则降级引擎。
 * 当全部在线模型不可用（未配置 Key、超时、报错）时启用，保证系统仍可完整演示。
 * 关键约束：只归纳调用方传入的真实候选数据，绝不生成数据库中不存在的实体或名额。
 */
@Component
public class LocalRuleProvider implements LlmProvider {

    @Override public String getProviderName() { return "local"; }
    @Override public String getModelName() { return "local-rule-fallback"; }
    @Override public boolean isAvailable() { return true; }

    @Override
    public String chat(String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds) {
        String task = extractTag(systemPrompt, "TASK");
        List<String> candidates = extractCandidates(userPrompt);
        StringBuilder sb = new StringBuilder();
        sb.append("【本地规则引擎】当前未配置可用的在线大模型密钥，以下说明由系统依据数据库真实候选数据按规则生成。\n\n");
        if (candidates.isEmpty()) {
            switch (task) {
                case "DOC_QA" -> sb.append("知识库中未检索到与该问题相关的文档片段，因此不给出结论。")
                        .append("建议先在 AI 学习中心上传相关课程资料或科研指南，再重新提问；也可调整提问中的关键词。");
                case "GROWTH" -> sb.append("该学生目前尚无成长成果、学习记录或计划入库，系统没有可分析的真实数据。")
                        .append("建议先在成长画像中心登记一项技能或学习成果，再生成发展建议。");
                case "SUMMARY" -> sb.append("资源库中未检索到与关键词匹配的已审核资源。")
                        .append("建议更换关键词，或在资源中心上传并等待管理员审核后再检索。");
                default -> sb.append("系统未检索到符合条件的候选数据，因此不给出推荐。请调整筛选条件或补充画像后再试。");
            }
            sb.append("\n\n说明：AI 生成的建议为辅助内容，不代表教师正式意见或课程成绩。");
            return sb.toString();
        }
        sb.append("一、候选概况\n系统按硬条件过滤后得到 ").append(candidates.size())
          .append(" 条真实候选，按匹配得分从高到低排列：\n");
        int n = Math.min(candidates.size(), 5);
        for (int i = 0; i < n; i++) sb.append(i + 1).append(". ").append(candidates.get(i)).append("\n");
        sb.append("\n二、匹配说明\n得分由技能交集、研究兴趣、时间投入与背景适配等维度加权计算，");
        sb.append("候选均来自本地数据库，未做任何虚构扩充。\n");
        sb.append("\n三、能力差距与建议\n");
        switch (task) {
            case "TEACHER_MATCH" -> sb.append("建议对照首位导师的研究方向补齐对应基础课程，")
                    .append("再通过导师详情页查看指导偏好并提交联系意向；").append("最终选择以学院审核与实际沟通为准。");
            case "PROJECT_MATCH" -> sb.append("建议先核对项目技能要求与截止时间，")
                    .append("在申请说明中写明已具备的技能与可投入时间，再提交申请等待教师审核。");
            case "GROWTH" -> sb.append("建议优先补齐与现有记录衔接最紧密的一项能力，")
                    .append("并把下一阶段成果登记到成长画像，形成可追踪的闭环。");
            case "DOC_QA" -> sb.append("以上结论仅依据检索到的文档片段归纳，")
                    .append("请以文档原文与学院正式通知为准。");
            default -> sb.append("建议结合候选详情与自身时间安排，选择一条可执行的路径并记录进展。");
        }
        sb.append("\n\n说明：AI 生成的建议为辅助内容，不代表教师正式意见或课程成绩。");
        return sb.toString();
    }

    private String extractTag(String systemPrompt, String key) {
        if (systemPrompt == null) return "GENERAL";
        for (String line : systemPrompt.split("\n")) {
            String t = line.trim();
            if (t.startsWith(key + "=")) return t.substring(key.length() + 1).trim();
        }
        return "GENERAL";
    }

    /** 约定：调用方把真实候选以 "- " 开头的行放入 userPrompt */
    private List<String> extractCandidates(String userPrompt) {
        List<String> out = new ArrayList<>();
        if (userPrompt == null) return out;
        for (String line : userPrompt.split("\n")) {
            String t = line.trim();
            if (t.startsWith("- ")) out.add(t.substring(2).trim());
        }
        return out;
    }
}
