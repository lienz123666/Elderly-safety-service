package com.bishe.mqtt.service;

import com.bishe.mqtt.domain.dto.ElderRegisterReq;
import com.bishe.mqtt.domain.entity.Elder;

/**
 * @Describe 老人服务
 * @CreateTime 2025-12-20
 * @Author Lez
 */
public interface ElderService {
    Elder register(ElderRegisterReq req);
    Elder findByBindKey(String bindKey);
    Elder findById(Long id);
}
