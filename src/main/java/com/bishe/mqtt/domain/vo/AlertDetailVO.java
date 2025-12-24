package com.bishe.mqtt.domain.vo;

import com.bishe.mqtt.domain.entity.HealthAlert;
import com.bishe.mqtt.domain.entity.HealthMetric;
import lombok.Data;

import java.util.List;

/**
 * @Describe 告警详情：告警本体 + 证据窗口曲线
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@Data
public class AlertDetailVO {
    private HealthAlert alert;
    private List<HealthMetric> metrics;
    private Object detail;
    
}
