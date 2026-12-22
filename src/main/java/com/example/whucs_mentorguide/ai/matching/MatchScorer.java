package com.example.whucs_mentorguide.ai.matching;

import com.example.whucs_mentorguide.entity.Project;
import com.example.whucs_mentorguide.entity.ProjectSkill;
import com.example.whucs_mentorguide.entity.StudentProfile;
import com.example.whucs_mentorguide.entity.StudentSkill;
import com.example.whucs_mentorguide.entity.Teacher;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 智能匹配算法（不依赖大模型，结果稳定可复现）。
 * 导师：S = 0.30R + 0.25K + 0.20I + 0.15T + 0.10E
 * 项目：P = 0.35K + 0.25I + 0.20T + 0.10D + 0.10G
 * 每项归一化到 0-100；大模型只负责解释这些真实候选，不能虚构导师或名额。
 */
@Component
public class MatchScorer {

    private static final List<String> DICT = Arrays.asList(
            "Python", "Java", "C++", "JavaScript", "Vue", "Spring Boot", "MySQL", "数据库",
            "数据分析", "数据挖掘", "机器学习", "深度学习", "人工智能", "计算机视觉",
            "自然语言处理", "图像处理", "智能检测", "数学建模", "统计分析", "SPSS",
            "论文写作", "文献检索", "科研入门", "课程设计", "系统设计", "前端开发",
            "后端开发", "算法设计", "可视化", "嵌入式", "电子设计", "创新创业");

    /** 学生上下文：全部来自数据库真实记录 */
    public static class StudentContext {
        public StudentProfile profile;
        public Set<String> skills = new HashSet<>();
        public Set<String> interests = new HashSet<>();
        public int weeklyHours = 8;
        public int skillCount = 0;
        public String major = "";
        public String describe() {
            return "专业=" + (major.isEmpty() ? "未填写" : major)
                    + "；技能=" + (skills.isEmpty() ? "未填写" : String.join("、", skills))
                    + "；兴趣=" + (interests.isEmpty() ? "未填写" : String.join("、", interests))
                    + "；每周可投入=" + weeklyHours + "小时";
        }
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ScoreDetail {
        private double total;
        private String breakdown;
    }

    public StudentContext buildContext(StudentProfile profile, List<StudentSkill> skillList) {
        StudentContext c = new StudentContext();
        c.profile = profile;
        if (profile != null) {
            c.major = nullToEmpty(profile.getMajor());
            c.interests.addAll(extract(profile.getResearchInterests()));
            c.interests.addAll(extract(profile.getLearningGoals()));
            c.interests.addAll(extract(profile.getCollege()));
        }
        if (skillList != null) {
            for (StudentSkill s : skillList) {
                if (s != null && s.getSkillName() != null) c.skills.addAll(extract(s.getSkillName()));
            }
            c.skillCount = skillList.size();
        }
        return c;
    }

    /** 导师评分：R 方向 / K 技能 / I 兴趣 / T 时间 / E 指导经验 */
    public ScoreDetail teacherScore(Teacher t, StudentContext c) {
        Set<String> area = extract(t.getResearchArea());
        area.addAll(extract(t.getTitle()));
        area.addAll(extract(t.getDepartment()));
        double R = 100 * coverage(c.interests, area);
        double K = 100 * coverage(c.skills, area);
        double I = 100 * jaccard(c.interests, area);
        // 时间维度：学生可投入越充裕，越能适配需要较多组会投入的导师（此处以职称为代理指标）
        double need = ("教授".equals(t.getTitle()) || "研究员".equals(t.getTitle())) ? 8 : 6;
        double T = 100 * clamp(1 - Math.abs(c.weeklyHours - need) / 10.0);
        int rc = t.getRecommendcount() == null ? 0 : t.getRecommendcount();
        double E = 100 * clamp(rc / 20.0);
        double total = 0.30 * R + 0.25 * K + 0.20 * I + 0.15 * T + 0.10 * E;
        String bd = String.format("方向相似=%.0f 技能=%.0f 兴趣=%.0f 时间=%.0f 指导经验=%.0f", R, K, I, T, E);
        return new ScoreDetail(round(total), bd);
    }

    /** 项目评分：K 技能 / I 兴趣 / T 时间 / D 专业背景 / G 难度适配 */
    public ScoreDetail projectScore(Project p, List<ProjectSkill> skills, StudentContext c) {
        Set<String> need = new HashSet<>();
        for (ProjectSkill s : skills) if (s != null) need.addAll(extract(s.getSkillName()));
        if (need.isEmpty()) need.addAll(extract(p.getRequiredSkills()));
        double K = 100 * coverage(c.skills, need);
        Set<String> desc = extract(p.getDescription());
        desc.addAll(extract(p.getTitle()));
        desc.addAll(extract(p.getRequiredSkills()));
        double I = 100 * jaccard(c.interests, desc);
        int hours = p.getWeeklyHours() == null ? 5 : p.getWeeklyHours();
        double T = 100 * clamp(1 - Math.abs(c.weeklyHours - hours) / 12.0);
        double D = 100 * (c.major.isEmpty() ? 0.5 : coverage(extract(c.major), extract(p.getDescription())));
        int recruit = p.getRecruitCount() == null ? 1 : p.getRecruitCount();
        double G = 100 * clamp(0.4 + 0.15 * c.skillCount + 0.05 * recruit);
        double total = 0.35 * K + 0.25 * I + 0.20 * T + 0.10 * D + 0.10 * G;
        String bd = String.format("技能=%.0f 兴趣=%.0f 时间=%.0f 背景=%.0f 难度适配=%.0f", K, I, T, D, G);
        return new ScoreDetail(round(total), bd);
    }

    /** 关键词抽取：词典命中 + 分隔符切分，避免对中文长句做无意义字符比对 */
    public Set<String> extract(String text) {
        Set<String> out = new HashSet<>();
        if (text == null || text.isBlank()) return out;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : DICT) {
            if (lower.contains(word.toLowerCase(Locale.ROOT))) out.add(word);
        }
        for (String part : text.split("[、,，;；/\\s|·()（）\\[\\]]+")) {
            String t = part.trim();
            if (t.length() >= 2 && t.length() <= 12) out.add(t);
        }
        return out;
    }

    private double coverage(Set<String> have, Set<String> need) {
        if (need.isEmpty()) return 0.5;
        if (have.isEmpty()) return 0.0;
        int hit = 0;
        for (String n : need) if (have.contains(n)) hit++;
        return (double) hit / need.size();
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int hit = 0;
        for (String x : a) if (b.contains(x)) hit++;
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) hit / union.size();
    }

    private double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private double round(double v) { return Math.round(v * 10) / 10.0; }
    private String nullToEmpty(String s) { return s == null ? "" : s; }
}
