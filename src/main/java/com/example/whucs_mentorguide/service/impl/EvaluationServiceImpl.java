package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Evaluation;
import com.example.whucs_mentorguide.mapper.EvaluationMapper;
import com.example.whucs_mentorguide.service.EvaluationService;
import com.example.whucs_mentorguide.service.TeacherService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EvaluationServiceImpl implements EvaluationService {

    private static final Logger log = LoggerFactory.getLogger(EvaluationServiceImpl.class);

    @Resource
    private EvaluationMapper evaluationMapper;

    @Resource
    private TeacherService teacherService;

    // 内存缓存，记录 "IP-teacherId-日期" -> 次数
    private static final Map<String, Integer> evaluationLimitCache = new ConcurrentHashMap<>();
    private static LocalDate lastCleanupDate = LocalDate.now();

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.indexOf(",") > 0) {
            ip = ip.substring(0, ip.indexOf(","));
        }
        return ip;
    }

    private void cleanupExpiredRecords() {
        LocalDate today = LocalDate.now();
        if (!today.equals(lastCleanupDate)) {
            evaluationLimitCache.clear();
            lastCleanupDate = today;
            log.info("已清理过期评价限制记录");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> insert(Evaluation evaluation, HttpServletRequest request) {
        if (evaluation == null) {
            return Result.error("-1", "评价数据不能为空");
        }
        if (evaluation.getTeacherId() == null) {
            return Result.error("-1", "教师ID不能为空");
        }
        if (evaluation.getContent() == null || evaluation.getContent().trim().isEmpty()) {
            return Result.error("-1", "评价内容不能为空");
        }
        if (evaluation.getTeacherName() == null || evaluation.getTeacherName().trim().isEmpty()) {
            return Result.error("-1", "教师姓名不能为空");
        }

        try {
            cleanupExpiredRecords();
            String clientIp = getClientIp(request);
            String today = LocalDate.now().toString();
            String limitKey = clientIp + "-" + evaluation.getTeacherId() + "-" + today;

            Integer count = evaluationLimitCache.getOrDefault(limitKey, 0);
            if (count >= 1) {
                return Result.error("-1", "您今天已经评价过该教师，请明天再试");
            }

            evaluation.setCreatedAt(new java.sql.Timestamp(System.currentTimeMillis()));
            evaluationMapper.insert(evaluation);

            Result<?> updateResult = teacherService.incrementRecommendCount(evaluation.getTeacherId());
            if ("0".equals(updateResult.getCode())) {
                log.info("教师推荐数已更新: teacherId={}, count={}",
                        evaluation.getTeacherId(), updateResult.getData());
            } else {
                log.info("未找到教师或推荐数更新跳过: teacherId={}", evaluation.getTeacherId());
            }

            evaluationLimitCache.put(limitKey, count + 1);
            return Result.success();
        } catch (Exception e) {
            log.error("保存评价失败", e);
            return Result.error("-1", "保存评价失败：" + e.getMessage());
        }
    }

    @Override
    public Result<?> findByID(Integer id) {
        return Result.success(evaluationMapper.selectById(id));
    }

    @Override
    public Result<?> findAllEvaluations() {
        return Result.success(evaluationMapper.selectList(null));
    }

    @Override
    public Result<?> findRecentEvaluations() {
        List<Evaluation> evaluations = evaluationMapper.selectList(
                Wrappers.<Evaluation>lambdaQuery()
                        .orderByDesc(Evaluation::getCreatedAt)
                        .last("LIMIT 5")
        );
        return Result.success(evaluations);
    }

    @Override
    public Result<?> findByTeacherId(Integer teacherId) {
        LambdaQueryWrapper<Evaluation> wrapper = Wrappers.<Evaluation>lambdaQuery()
                .eq(Evaluation::getTeacherId, teacherId);
        return Result.success(evaluationMapper.selectList(wrapper));
    }

    @Override
    public Result<?> delete(Integer id, String userId) {
        LambdaQueryWrapper<Evaluation> wrapper = Wrappers.<Evaluation>lambdaQuery()
                .eq(Evaluation::getId, id)
                .eq(Evaluation::getUserId, userId);
        evaluationMapper.delete(wrapper);
        return Result.success();
    }

    @Override
    public Result<?> canEvaluate(Integer teacherId, HttpServletRequest request) {
        cleanupExpiredRecords();
        String clientIp = getClientIp(request);
        String limitKey = clientIp + "-" + teacherId + "-" + LocalDate.now();
        Integer count = evaluationLimitCache.getOrDefault(limitKey, 0);
        return Result.success(count < 1);
    }
}
