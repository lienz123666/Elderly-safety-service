package com.bishe.mqtt.service;

import com.bishe.mqtt.domain.entity.HealthMetric;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @Describe 测量数据服务
 * @CreateTime 2025-12-20
 * @Author Lez
 */
public interface HealthMetricService {
    void saveMetric(HealthMetric metric);
    List<Long> findActiveElderIds(LocalDateTime from);
    List<HealthMetric> findWindowMetrics(Long elderId, LocalDateTime from);
    List<HealthMetric> rangeMetrics(Long elderId, LocalDateTime from, LocalDateTime to);
    
    List<HealthMetric> recentMetrics(Long elderId, int sec);
}
