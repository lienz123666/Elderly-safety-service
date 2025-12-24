package com.bishe.mqtt.domain.model;

import lombok.Data;

/**
 * @Describe 前端实时展示消息体（WebSocket推送）
 * @CreateTime 2025-12-23
 * @Author Lez
 */
@Data
public class RealtimeMetricMsg {
    private Long elderId;
    private String clientId;
    private String metricTime;      // ISO字符串，前端直接展示/绘图
    private Integer heart;
    private Integer breath;
    private Integer move;
    private String activityContext; // 站立/躺下（可空）
}
