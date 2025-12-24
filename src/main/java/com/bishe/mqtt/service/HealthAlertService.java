package com.bishe.mqtt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.bishe.mqtt.domain.entity.HealthAlert;

import java.time.LocalDateTime;

/**
 * @Describe 告警服务接口
 * @CreateTime 2025-12-24
 * @Author Lez
 */
public interface HealthAlertService {
    
    boolean existsRecent(Long elderId, String alertType, LocalDateTime from);
    
    void save(HealthAlert alert);
    
    /**
     * 列表（默认口径建议：status=NEW, minSeverity=2）
     * elderId 可为空：为空则表示全局列表
     */
    IPage<HealthAlert> page(Long elderId, String status, Integer minSeverity, int page, int size);
    
    HealthAlert getById(Long id);
    
    HealthAlert ack(Long id, String opBy);
    
    HealthAlert resolve(Long id, String opBy);
    
    HealthAlert ignore(Long id, String opBy, String reason);
    
    // severity=2/3 且 NEW 才推送
    void pushIfNeeded(HealthAlert alert);
    
    HealthAlert saveOrMerge(HealthAlert incoming, int mergeSeconds);
    
    long countNewSev2Plus(Long elderId);
    
    long countNewGlobal(int minSeverity);
    
    int ackAllNewSev2Plus(Long elderId, String opBy);
}
