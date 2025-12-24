package com.bishe.mqtt.domain.enums;

/**
 * @Describe 活动情境枚举（站立/躺下）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
public enum ActivityContext {
    站立, 躺下;

    public static ActivityContext of(String v) {
        if (v == null || v.isBlank()) return null;
        for (ActivityContext c : values()) {
            if (c.name().equals(v)) return c;
        }
        return null;
    }
}
