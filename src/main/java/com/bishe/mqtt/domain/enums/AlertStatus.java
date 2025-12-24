package com.bishe.mqtt.domain.enums;

/**
 * @Describe 告警状态机：NEW->ACKED->RESOLVED，允许IGNORED
 * @CreateTime 2025-12-24
 * @Author Lez
 */
public enum AlertStatus {
    NEW, ACKED, RESOLVED, IGNORED
}
