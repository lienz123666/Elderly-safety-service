package com.bishe.mqtt.service.ai;

import com.bishe.mqtt.domain.model.LlmResult;
import com.bishe.mqtt.domain.model.WindowSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * @Describe 可疑窗口 -> 调用LLM -> 解析JSON输出
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WindowLlmAnalyzeServiceImpl implements WindowLlmAnalyzeService {
    
    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public LlmResult analyze(WindowSummary summary) {
        try {
            String prompt = buildPrompt(summary);
            
            String content = chatClient.prompt().user(prompt).call().content();
            String clean = (content == null) ? "" : content.replaceAll("```json|```", "").trim();
            
            // 关键：截取第一个 { ... }，防止模型多说一句话导致JSON解析失败
            String json = extractJsonObject(clean);
            if (json.isBlank()) {
                log.warn("【AI 判定空返回】elderId={}, raw={}", summary.getElderId(), content);
                return null;
            }
            
            log.info("【AI 诊断】老人ID: {}, 结果长度: {}", summary.getElderId(), json.length());
            return objectMapper.readValue(json, LlmResult.class);
        } catch (Exception e) {
            log.error("【AI 判定失败】老人ID: {}, 原因: {}", summary.getElderId(), e.getMessage());
            return null;
        }
    }
    
    // 关键逻辑注释：从任意文本中提取最外层 JSON 对象
    private String extractJsonObject(String text) {
        if (text == null) return "";
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) return "";
        return text.substring(start, end + 1).trim();
    }
    
    // 你项目里原本的prompt构建方式保留即可（这里仅占位）
    private String buildPrompt(WindowSummary summary) {
        return """
                你是养老健康监护系统异常判定助手，只能输出严格JSON，不得输出多余文字。
                输入窗口摘要：%s
                输出字段：
                { "isAbnormal": true/false, "abnormalType":"string", "severity":1|2|3, "confidence":0~1,
                  "reasons":[], "suggestions":[] }
                """.formatted(summary);
    }
}
