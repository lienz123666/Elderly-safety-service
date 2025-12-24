package com.bishe.mqtt.domain.model;

import lombok.Data;

import java.util.List;

/**
 * @Describe LLM判定输出（强制JSON）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Data
public class LlmResult {
    public boolean isAbnormal;
    public String abnormalType;  // move_abnormal/tachycardia/...
    public int severity;         // 1/2/3
    public double confidence;    // 0-1
    public List<String> reasons;
    public List<String> suggestions;
}
