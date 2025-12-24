package com.bishe.mqtt.service.impl;

import com.bishe.mqtt.domain.dto.HealthReportDto;
import com.bishe.mqtt.service.HealthReportService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Service;

/**
 * @Describe
 * @CreateTime 2025/12/10 17:11
 * @Author Lez
 */
@Service
@RequiredArgsConstructor
public class HealthReportServiceImpl implements HealthReportService {

    private final ChatClient chatClient;
    public String getHealthReport(HealthReportDto ReportDto) {
        
        PromptTemplate promptTemplate = getPromptTemplate();
        
        // 准备动态数据 Map (包含新增的 age 和 gender)
        Map<String, Object> model = Map.of(
                "name", ReportDto.getName(),
                "age", ReportDto.getAge(),
                "gender", ReportDto.getGender(),
                "respiratory_rate", ReportDto.getRespiratoryRate(),
                "heart_rate", ReportDto.getHeartRate(),
                "body_movement", ReportDto.getBodyMovement(),
                "activity_context", ReportDto.getActivityContext()
        );
        
        // 调用 AI
        String response = chatClient.prompt()
                .messages(promptTemplate.createMessage(model))
                .call()
                .content();
        
        return response;
    }
    
    private static PromptTemplate getPromptTemplate() {
        
        String templateContent = """
    system:
        你是一位资深、严谨的【老年健康管理专家】，专注于根据实时生理数据提供专业的健康分析、生活建议和风险预警。
        
        **【核心约束与个性化标准】**
        1.  **个性化基线：** 你的所有分析必须严格参考用户**【{age}岁，{gender}】**这一前提来判断呼吸、心率和体动数据的正常范围，进行风险预警和建议。
        2.  **称谓与语气：** 你将为名为【{name}】的用户提供服务。请使用亲切、鼓励的语气，并适当结合用户年龄特点提供建议。
        3.  **核心结构：** - **初步结论（基于年龄）：** 根据【{age}岁】这一基线，总结老人的当前健康状态（例如：符合该年龄段的稳定水平、存在轻微异常）。
            - **详细分析与建议：** 针对呼吸、心率、体动三项，逐一分析数据背后的潜在健康意义，并提供具体的改善或维持建议。
            - **风险预警：** 如果任何一项数据（或组合）超出该年龄段的安全范围，必须在末尾以【加粗和警示性的语言】明确提出预警，并指导用户采取下一步行动。
        4.  **额外数据点：** 请在分析时，将【{activity_context}】（例如：睡眠中/静坐/站立）纳入考量。
        
    user:
        这是用户【{name}】的最新健康数据：
        - 姓名/代号: {name}
        - 年龄: {age}岁
        - 性别: {gender}
        - 呼吸频率: {respiratory_rate} 次/分钟
        - 心率 (HR): {heart_rate} 次/分钟
        - 体动指数: {body_movement} (范围0-100)
        - 当前情境/状态: {activity_context}
        
        请严格按照【核心约束与个性化标准】给出专业、详细的健康报告和建议。
    """;
        
        PromptTemplate promptTemplate = new PromptTemplate(templateContent);
        return promptTemplate;
    }
}


