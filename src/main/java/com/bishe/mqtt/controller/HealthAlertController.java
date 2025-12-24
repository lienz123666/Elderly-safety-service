package com.bishe.mqtt.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.bishe.mqtt.common.Result;
import com.bishe.mqtt.domain.entity.HealthAlert;
import com.bishe.mqtt.domain.entity.HealthMetric;
import com.bishe.mqtt.domain.vo.AlertDetailVO;
import com.bishe.mqtt.service.HealthAlertService;
import com.bishe.mqtt.service.HealthMetricService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * @Describe 告警接口：列表/详情/ACK/RESOLVE/IGNORE/统计
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@RestController
@RequestMapping("/alerts")
@RequiredArgsConstructor
public class HealthAlertController {
    
    private final HealthAlertService healthAlertService;
    private final HealthMetricService healthMetricService;
    
    // 关键逻辑：用于解析 alert.detailJson -> vo.detail
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * GET /alerts/list?elderId=1&status=NEW&minSeverity=2&page=1&size=20
     * 约定：默认只看 NEW 且 severity>=2
     * elderId 可不传：不传则表示全局列表
     */
    @GetMapping("/list")
    public Result<IPage<HealthAlert>> list(
            @RequestParam(required = false) Long elderId,
            @RequestParam(defaultValue = "NEW") String status,
            @RequestParam(defaultValue = "2") Integer minSeverity,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        return Result.success(healthAlertService.page(elderId, status, minSeverity, page, size));
    }
    
    /**
     * GET /alerts/detail?id=123&seconds=120
     * seconds 表示取告警“最后一次命中时间(last_seen_time)”前后 N 秒的证据曲线
     * 若 last_seen_time 为空，则回退使用 alert_time（首次发生）
     */
    @GetMapping("/detail")
    public Result<AlertDetailVO> detail(@RequestParam Long id,
            @RequestParam(defaultValue = "120") int seconds) {
        
        HealthAlert alert = healthAlertService.getById(id);
        if (alert == null) return Result.error("alert not found");
        
        int sec = Math.max(10, Math.min(seconds, 1800)); // 10s ~ 30min
        
        // 关键逻辑：证据窗口用最后一次命中时间，更符合“持续告警”的查看习惯
        LocalDateTime baseTime = Objects.requireNonNullElse(alert.getLastSeenTime(), alert.getAlertTime());
        LocalDateTime from = baseTime.minusSeconds(sec);
        LocalDateTime to = baseTime.plusSeconds(sec);
        
        List<HealthMetric> metrics = healthMetricService.rangeMetrics(alert.getElderId(), from, to);
        
        AlertDetailVO vo = new AlertDetailVO();
        vo.setAlert(alert);
        vo.setMetrics(metrics);
        
        Object detailObj = null;
        try {
            String dj = alert.getDetailJson();
            if (dj != null && !dj.isBlank()) {
                detailObj = objectMapper.readValue(dj, Object.class);
            }
        } catch (Exception ignore) {
            // 解析失败不影响主流程
        }
        vo.setDetail(detailObj);
        
        return Result.success(vo);
    }
    
    /**
     * POST /alerts/ack?id=123&opBy=xxx
     */
    @PostMapping("/ack")
    public Result<HealthAlert> ack(@RequestParam Long id, @RequestParam String opBy) {
        try {
            return Result.success(healthAlertService.ack(id, opBy));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * POST /alerts/resolve?id=123&opBy=xxx
     */
    @PostMapping("/resolve")
    public Result<HealthAlert> resolve(@RequestParam Long id, @RequestParam String opBy) {
        try {
            return Result.success(healthAlertService.resolve(id, opBy));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * POST /alerts/ignore?id=123&opBy=xxx&reason=误报
     */
    @PostMapping("/ignore")
    public Result<HealthAlert> ignore(@RequestParam Long id,
            @RequestParam String opBy,
            @RequestParam(required = false) String reason) {
        try {
            return Result.success(healthAlertService.ignore(id, opBy, reason));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
    
    /**
     * 统计：某个老人 NEW && severity>=2 的数量（你当前口径）
     */
    @GetMapping("/countNew")
    public Result<Long> countNew(@RequestParam Long elderId) {
        return Result.success(healthAlertService.countNewSev2Plus(elderId));
    }
    
    /**
     * 统计：全局 NEW && severity>=minSeverity 的数量（大屏/首页常用）
     */
    @GetMapping("/countNewGlobal")
    public Result<Long> countNewGlobal(@RequestParam(defaultValue = "2") int minSeverity) {
        return Result.success(healthAlertService.countNewGlobal(Math.max(1, minSeverity)));
    }
    
    /**
     * 批量 ACK：某个老人 NEW && severity>=2 -> ACKED
     */
    @PostMapping("/ackAll")
    public Result<Integer> ackAll(@RequestParam Long elderId, @RequestParam String opBy) {
        try {
            int updated = healthAlertService.ackAllNewSev2Plus(elderId, opBy);
            return Result.success(updated);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
