package com.bishe.mqtt.controller;

import com.bishe.mqtt.common.Result;
import com.bishe.mqtt.domain.entity.HealthMetric;
import com.bishe.mqtt.service.HealthMetricService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @Describe 历史数据接口：页面首次加载先拉最近N秒，再接WebSocket实时流
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@RestController
@RequestMapping("/metrics")
@RequiredArgsConstructor
public class MetricsController {
    
    private final HealthMetricService healthMetricService;
    
    /**
     * GET /metrics/recent?elderId=1&seconds=60
     */
    @GetMapping("/recent")
    public Result<List<HealthMetric>> recent(@RequestParam("elderId") Long elderId,
            @RequestParam(value = "seconds", defaultValue = "60") Integer seconds) {
        
        int sec = Math.max(1, Math.min(seconds, 3600)); // 最多取1小时，避免一次拉太多
        List<HealthMetric> list = healthMetricService.recentMetrics(elderId, sec);
        return Result.success(list);
    }
}
