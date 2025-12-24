package com.bishe.mqtt.job;

import com.bishe.mqtt.domain.entity.Elder;
import com.bishe.mqtt.domain.entity.HealthAlert;
import com.bishe.mqtt.domain.entity.HealthMetric;
import com.bishe.mqtt.domain.model.LlmResult;
import com.bishe.mqtt.domain.model.RuleDecision;
import com.bishe.mqtt.domain.model.WindowSummary;
import com.bishe.mqtt.service.ElderService;
import com.bishe.mqtt.service.HealthAlertService;
import com.bishe.mqtt.service.HealthMetricService;
import com.bishe.mqtt.service.ai.WindowLlmAnalyzeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * @Describe 60秒窗口异常检测：并行处理 + 规则先筛 + LLM 判定
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WindowAnomalyJob {

    private final HealthMetricService healthMetricService;
    private final ElderService elderService;
    private final HealthAlertService healthAlertService;
    private final WindowLlmAnalyzeService windowLlmAnalyzeService;
    
    @Qualifier("anomalyExecutor")
    private final Executor executor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedDelay = 30_000)
    public void run() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusSeconds(60);

        // 1) 找出最近一分钟有数据的活跃老人
        List<Long> elderIds = healthMetricService.findActiveElderIds(from);
        if (elderIds.isEmpty()) return;

        log.info("开始新一轮异常检测，活跃老人数量: {}", elderIds.size());

        // 2) 并行化执行处理逻辑
        List<CompletableFuture<Void>> futures = elderIds.stream()
                .map(elderId -> CompletableFuture.runAsync(() -> {
                    try {
                        processElderLogic(elderId, from, now);
                    } catch (Exception e) {
                        log.error("处理老人 ID: {} 时发生非预期错误: ", elderId, e);
                    }
                }, executor))
                .toList();

        // 3) 等待本轮所有任务结束，防止任务堆积
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("本轮所有老人的异常检测已处理完成");
    }

    /**
     * 单个老人的核心处理逻辑（运行在子线程）
     */
    private void processElderLogic(Long elderId, LocalDateTime from, LocalDateTime now) {
        List<HealthMetric> metrics = healthMetricService.findWindowMetrics(elderId, from);
        if (metrics == null || metrics.isEmpty()) return;

        Elder elder = elderService.findById(elderId);
        if (elder == null) return;

        // 构建窗口特征摘要
        WindowSummary summary = buildSummary(metrics, elder, from, now);

        // A. 规则过滤
        RuleDecision decision = decide(summary);
        
        // 直接触发硬规则告警 (CODE 来源)
        if (decision.directAlert) {
            saveAlert(elderId, metrics.get(metrics.size() - 1).getId(), now,
                    decision.alertType, decision.severity, "CODE",
                    detailJson(summary, null));
            return;
        }

        // 如果既不危险也不可疑，直接结束
        if (!decision.needLlm) return;

        // B. 可疑情况：调用 AI 分析
        log.debug("老人 {} 状态可疑，正在请求 AI 深度判定...", elderId);
        LlmResult llm = windowLlmAnalyzeService.analyze(summary);
        
        if (llm != null && llm.isAbnormal && llm.confidence >= 0.70) {
            saveAlert(elderId, metrics.get(metrics.size() - 1).getId(), now,
                    llm.abnormalType, llm.severity, "LLM",
                    detailJson(summary, llm));
        }
    }

    /**
     * 规则判定逻辑
     */
    private RuleDecision decide(WindowSummary s) {
        // 1. 极值硬规则
        if (s.getHeartMax() != null && s.getHeartMax() >= 180) return RuleDecision.direct("tachycardia", 3);
        if (s.getHeartMin() != null && s.getHeartMin() <= 40)  return RuleDecision.direct("bradycardia", 3);
        if (s.getBreathMax() != null && s.getBreathMax() >= 40) return RuleDecision.direct("resp_high", 3);
        if (s.getBreathMin() != null && s.getBreathMin() <= 6)  return RuleDecision.direct("resp_low", 3);

        // 2. 数据质量规则
        if (s.getMissingRate() != null && s.getMissingRate() >= 0.50) return RuleDecision.direct("data_quality", 2);

        // 3. 行为关联的可疑逻辑
        boolean lying = "躺下".equals(s.getContextDominant());
        boolean suspicious = false;

        // 异常体动、心率剧烈波动、睡眠状态下的异常心率
        if (lying && s.getMoveOver10Ratio() != null && s.getMoveOver10Ratio() >= 0.30) suspicious = true;
        if (s.getHeartRange() != null && s.getHeartRange() >= 40) suspicious = true;
        if (lying && s.getHeartAvg() != null && s.getHeartAvg() >= 110) suspicious = true;

        return suspicious ? RuleDecision.suspicious() : RuleDecision.ok();
    }

    /**
     * 特征提取：将60秒内的指标聚合为统计摘要
     */
    private WindowSummary buildSummary(List<HealthMetric> metrics, Elder elder, LocalDateTime from, LocalDateTime to) {
        WindowSummary s = new WindowSummary();
        s.setElderId(elder.getId());
        s.setAge(elder.getAge());
        s.setGender(elder.getGender());
        s.setFrom(from);
        s.setTo(to);

        int points = metrics.size();
        int expected = 30; // 假设 2秒/个点
        s.setPoints(points);
        s.setExpected(expected);
        s.setMissingRate(Math.max(0, (expected - points) / (double) expected));

        // 统计各项指标（过滤 null，避免异常）
        IntSummaryStatistics heartStats = metrics.stream()
                .map(HealthMetric::getHeart)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .summaryStatistics();
        IntSummaryStatistics breathStats = metrics.stream()
                .map(HealthMetric::getBreath)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .summaryStatistics();
        IntSummaryStatistics moveStats = metrics.stream()
                .map(HealthMetric::getMove)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .summaryStatistics();

        Integer heartFirst = firstNonNull(metrics, HealthMetric::getHeart);
        Integer heartLast = lastNonNull(metrics, HealthMetric::getHeart);

        if (heartStats.getCount() > 0) {
            s.setHeartMin(heartStats.getMin());
            s.setHeartMax(heartStats.getMax());
            s.setHeartAvg(heartStats.getAverage());
            if (heartFirst != null && heartLast != null) {
                s.setHeartFirst(heartFirst);
                s.setHeartLast(heartLast);
                s.setHeartRange(heartStats.getMax() - heartStats.getMin());
                s.setHeartSlope((heartLast - heartFirst) / 60.0);
            }
        }

        if (breathStats.getCount() > 0) {
            s.setBreathMin(breathStats.getMin());
            s.setBreathMax(breathStats.getMax());
            s.setBreathAvg(breathStats.getAverage());
            s.setBreathRange(breathStats.getMax() - breathStats.getMin());
        }

        if (moveStats.getCount() > 0) {
            s.setMoveMax(moveStats.getMax());
            s.setMoveAvg(moveStats.getAverage());
        }

        long moveCount = metrics.stream().filter(m -> m.getMove() != null).count();
        long over10 = metrics.stream().filter(m -> m.getMove() != null && m.getMove() > 10).count();
        s.setMoveOver10Ratio(moveCount > 0 ? over10 / (double) moveCount : 0.0);

        // 主要状态识别
        Map<String, Long> contextMap = metrics.stream()
                .filter(m -> m.getActivityContext() != null)
                .collect(Collectors.groupingBy(HealthMetric::getActivityContext, Collectors.counting()));
        
        String dominant = contextMap.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("未知");
        
        s.setContextDominant(dominant);
        return s;
    }

    private Integer firstNonNull(List<HealthMetric> metrics, java.util.function.Function<HealthMetric, Integer> getter) {
        for (HealthMetric metric : metrics) {
            Integer value = getter.apply(metric);
            if (value != null) return value;
        }
        return null;
    }

    private Integer lastNonNull(List<HealthMetric> metrics, java.util.function.Function<HealthMetric, Integer> getter) {
        for (int i = metrics.size() - 1; i >= 0; i--) {
            Integer value = getter.apply(metrics.get(i));
            if (value != null) return value;
        }
        return null;
    }
    private void saveAlert(Long elderId, Long metricId, LocalDateTime alertTime,
            String alertType, int severity, String source, String detailJson) {
        
        HealthAlert a = new HealthAlert();
        a.setElderId(elderId);
        a.setMetricId(metricId);
        a.setAlertTime(alertTime);
        a.setAlertType(alertType);
        a.setSeverity(severity);
        a.setSource(source);
        a.setDetailJson(detailJson);
        a.setCreatedAt(LocalDateTime.now());
        
        a.setStatus("NEW");
        a.setOpBy("SYSTEM");
        a.setOpTime(LocalDateTime.now());
        
        // 10分钟合并（600秒）
        healthAlertService.saveOrMerge(a, 600);
        
        log.warn("已生成/合并告警: 老人ID={}, 类型={}, 严重度={}, 来源={}", elderId, alertType, severity, source);
    }
    
  

    
    
    private String detailJson(WindowSummary summary, LlmResult llm) {
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("summary", summary);
            if (llm != null) m.put("llm", llm);
            return objectMapper.writeValueAsString(m);
        } catch (Exception e) {
            return "{\"error\":\"serialize_failed\"}";
        }
    }
}
