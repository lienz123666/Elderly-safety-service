package com.bishe.mqtt.domain.dto;

import lombok.Data;

/**
 * @Describe MQTT原始测量消息（优化A：payload为原始JSON）
 * @CreateTime 2025-12-23
 * @Author Lez
 */
@Data
public class MetricPayload {
    private Integer breath;
    private Integer heart;
    private Integer move;
    private String time;              // "HH:mm:ss.SSS"
    private String activityContext;   // "站立"/"躺下"（未来有就带，没有就null）
}
