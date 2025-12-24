package com.bishe.mqtt.domain.model;

import lombok.Data;

/**
 * @Describe WebSocket推送告警消息（用于弹窗/红点）
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@Data
public class AlertMsg {
    private Long id;
    private Long elderId;

    private String alertTime;   // ISO字符串
    private String lastSeenTime; // ISO字符串（最后一次命中）
    private String alertType;
    private Integer severity;   // 1/2/3
    private String source;      // CODE/LLM

    private String status;      // NEW/ACKED/RESOLVED/IGNORED
    private String title;       // 直接给前端展示
    private String brief;       // 简短说明（可空）
}
