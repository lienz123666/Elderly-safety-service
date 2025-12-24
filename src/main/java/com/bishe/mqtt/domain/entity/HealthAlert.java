package com.bishe.mqtt.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Describe 异常事件记录（alert_time=首次发生，last_seen_time=最后一次命中，detail_json=最新证据）
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@Data
@TableName("health_alert")
public class HealthAlert {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    @TableField("elder_id")
    private Long elderId;
    
    @TableField("metric_id")
    private Long metricId;
    
    /**
     * 首次发生时间（只在首次插入时确定，合并时不覆盖）
     */
    @TableField("alert_time")
    private LocalDateTime alertTime;
    
    @TableField("alert_type")
    private String alertType;
    
    @TableField("severity")
    private Integer severity;
    
    @TableField("source")
    private String source;
    
    /**
     * 只存最新一次证据（合并时直接覆盖即可）
     */
    @TableField("detail_json")
    private String detailJson;
    
    @TableField("created_at")
    private LocalDateTime createdAt;
    
    @TableField("status")
    private String status;      // NEW/ACKED/RESOLVED/IGNORED
    
    @TableField("op_by")
    private String opBy;        // 最后一次状态变更人/来源
    
    @TableField("op_time")
    private LocalDateTime opTime;  // 最后一次状态变更时间
    
    @TableField("op_note")
    private String opNote;      // 备注/忽略原因
    
    @TableField("hit_count")
    private Integer hitCount;           // 合并命中次数
    
    @TableField("last_seen_time")
    private LocalDateTime lastSeenTime; // 最后一次命中时间
}
