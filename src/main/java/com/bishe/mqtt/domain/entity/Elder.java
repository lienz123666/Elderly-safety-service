package com.bishe.mqtt.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Describe 老人基础信息（bind_key=MQTT clientId）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Data
@TableName("elder")
public class Elder {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private Integer age;
    private String gender;

    @TableField("bind_key")
    private String bindKey;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
