package com.bishe.mqtt.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Describe 解析后的测量数据
 * @CreateTime 2025-12-23
 * @Author Lez
 */
@Data
@TableName("health_metric")
public class HealthMetric {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long elderId;

    @TableField("metric_time")
    private LocalDateTime metricTime;

    private Integer breath;
    private Integer heart;
    private Integer move;

    @TableField("activity_context")
    private String activityContext;

    @TableField("raw_json")
    private String rawJson;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
