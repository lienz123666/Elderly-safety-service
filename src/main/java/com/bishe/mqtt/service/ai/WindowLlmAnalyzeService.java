package com.bishe.mqtt.service.ai;

import com.bishe.mqtt.domain.model.LlmResult;
import com.bishe.mqtt.domain.model.WindowSummary;

/**
 * @Describe 窗口可疑LLM判定
 * @CreateTime 2025-12-20
 * @Author Lez
 */
public interface WindowLlmAnalyzeService {
    LlmResult analyze(WindowSummary summary);
}
