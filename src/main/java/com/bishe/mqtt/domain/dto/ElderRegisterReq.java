package com.bishe.mqtt.domain.dto;

import lombok.Data;

/**
 * @Describe 老人登记请求（前端输入 + 绑定设备clientId）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Data
public class ElderRegisterReq {
    private String name;
    private Integer age;
    private String gender;
    /** 设备 MQTT clientId（bind_key） */
    private String bindKey;
}
