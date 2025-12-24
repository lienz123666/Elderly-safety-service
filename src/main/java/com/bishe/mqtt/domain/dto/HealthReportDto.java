package com.bishe.mqtt.domain.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class HealthReportDto {
    
    // 个性化信息
    @NotBlank(message = "姓名不能为空")
    private String name;

    @Min(value = 50, message = "年龄需大于50岁")
    private int age;

    @NotBlank(message = "性别不能为空")
    private String gender; // Male/Female/Other

    // 健康数据
    @NotNull(message = "呼吸频率不能为空")
    private Double respiratoryRate;

    @NotNull(message = "心率不能为空")
    private Double heartRate;

    @Min(value = 0, message = "体动指数不能为负")
    private int bodyMovement; // 0-100

    @NotBlank(message = "当前情境不能为空")
    private String activityContext;
}
