package com.bishe.mqtt.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Describe 规则判定结果：直接异常/可疑
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleDecision {
    public boolean directAlert;
    public String alertType;
    public int severity;

    public boolean needLlm;

    public static RuleDecision direct(String type, int sev) {
        return new RuleDecision(true, type, sev, false);
    }

    public static RuleDecision suspicious() {
        RuleDecision d = new RuleDecision();
        d.needLlm = true;
        return d;
    }

    public static RuleDecision ok() {
        return new RuleDecision(false, null, 0, false);
    }
}
