package com.bishe.mqtt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bishe.mqtt.domain.entity.HealthAlert;
import com.bishe.mqtt.domain.enums.AlertStatus;
import com.bishe.mqtt.domain.model.AlertMsg;
import com.bishe.mqtt.mapper.HealthAlertMapper;
import com.bishe.mqtt.service.HealthAlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @Describe 异常事件服务实现（alert_time=首次发生 + last_seen_time=最后命中 + detail_json=最新证据）
 * @CreateTime 2025-12-24
 * @Author Lez
 */
@Service
@RequiredArgsConstructor
public class HealthAlertServiceImpl implements HealthAlertService {
    
    private final HealthAlertMapper healthAlertMapper;
    private final SimpMessagingTemplate messagingTemplate;
    
    @Override
    public boolean existsRecent(Long elderId, String alertType, LocalDateTime from) {
        // 关键逻辑：只看“活跃告警”(NEW/ACKED)，且以 last_seen_time 优先作为最近命中判断
        Long cnt = healthAlertMapper.selectCount(new LambdaQueryWrapper<HealthAlert>()
                .eq(HealthAlert::getElderId, elderId)
                .eq(HealthAlert::getAlertType, alertType)
                .in(HealthAlert::getStatus, AlertStatus.NEW.name(), AlertStatus.ACKED.name())
                .and(w -> w.ge(HealthAlert::getLastSeenTime, from)
                        .or(x -> x.isNull(HealthAlert::getLastSeenTime)
                                .ge(HealthAlert::getAlertTime, from)))
        );
        return cnt != null && cnt > 0;
    }
    
    @Override
    public void save(HealthAlert alert) {
        if (alert == null) return;
        
        // 关键逻辑：时间补齐
        LocalDateTime now = alert.getAlertTime() != null ? alert.getAlertTime() : LocalDateTime.now();
        if (alert.getAlertTime() == null) alert.setAlertTime(now);
        
        // 关键逻辑：默认字段补齐（避免 job 不设置导致 NULL）
        if (alert.getStatus() == null) alert.setStatus(AlertStatus.NEW.name());
        if (alert.getOpBy() == null) alert.setOpBy("SYSTEM");
        if (alert.getOpTime() == null) alert.setOpTime(LocalDateTime.now());
        if (alert.getCreatedAt() == null) alert.setCreatedAt(LocalDateTime.now());
        
        // 关键逻辑：命中统计初始化
        if (alert.getHitCount() == null) alert.setHitCount(1);
        if (alert.getLastSeenTime() == null) alert.setLastSeenTime(now);
        
        healthAlertMapper.insert(alert);
        
        // 写完库再决定是否推送（NEW 且 severity>=2 才推）
        pushIfNeeded(alert);
    }
    
    /**
     * @Describe 事件合并：mergeSeconds 内同 elderId+alertType 合并到一条（活跃态 NEW/ACKED 才合并）
     * 规则：alert_time 只表示首次发生；last_seen_time 表示最后一次命中；detail_json 只保留最新证据
     */
    @Override
    public HealthAlert saveOrMerge(HealthAlert incoming, int mergeSeconds) {
        if (incoming == null) return null;
        
        LocalDateTime now = incoming.getAlertTime() != null ? incoming.getAlertTime() : LocalDateTime.now();
        if (incoming.getAlertTime() == null) incoming.setAlertTime(now);
        
        int win = Math.max(60, mergeSeconds);
        LocalDateTime from = now.minusSeconds(win);
        
        // 关键逻辑：查可合并“活跃告警”(NEW/ACKED)，以 last_seen_time 优先做窗口判断
        HealthAlert existing = healthAlertMapper.selectOne(new LambdaQueryWrapper<HealthAlert>()
                .eq(HealthAlert::getElderId, incoming.getElderId())
                .eq(HealthAlert::getAlertType, incoming.getAlertType())
                .in(HealthAlert::getStatus, AlertStatus.NEW.name(), AlertStatus.ACKED.name())
                .and(w -> w.ge(HealthAlert::getLastSeenTime, from)
                        .or(x -> x.isNull(HealthAlert::getLastSeenTime)
                                .ge(HealthAlert::getAlertTime, from)))
                .orderByDesc(HealthAlert::getLastSeenTime)
                .orderByDesc(HealthAlert::getAlertTime)
                .last("LIMIT 1"));
        
        // 1) 没有可合并的 -> 新建
        if (existing == null) {
            // 默认字段补齐
            if (incoming.getStatus() == null) incoming.setStatus(AlertStatus.NEW.name());
            if (incoming.getOpBy() == null) incoming.setOpBy("SYSTEM");
            if (incoming.getOpTime() == null) incoming.setOpTime(LocalDateTime.now());
            if (incoming.getCreatedAt() == null) incoming.setCreatedAt(LocalDateTime.now());
            
            // 命中统计初始化：首次发生=alert_time；最后命中=now
            if (incoming.getHitCount() == null) incoming.setHitCount(1);
            if (incoming.getLastSeenTime() == null) incoming.setLastSeenTime(now);
            
            healthAlertMapper.insert(incoming);
            pushIfNeeded(incoming);
            return incoming;
        }
        
        // 2) 合并：不改变 status/op_*（避免把人工操作覆盖掉）
        int oldSev = existing.getSeverity() == null ? 1 : existing.getSeverity();
        int newSev = incoming.getSeverity() == null ? 1 : incoming.getSeverity();
        int mergedSev = Math.max(oldSev, newSev);
        existing.setSeverity(mergedSev);
        
        // 关键逻辑：alert_time=首次发生（合并时不覆盖）
        if (existing.getAlertTime() == null) {
            existing.setAlertTime(now); // 极端情况下兜底
        }
        
        // 关键逻辑：last_seen_time=最后一次命中（每次合并都刷新）
        existing.setLastSeenTime(now);
        
        // 更新最新证据点/来源
        existing.setMetricId(incoming.getMetricId());
        if (incoming.getSource() != null && !incoming.getSource().isBlank()) {
            existing.setSource(incoming.getSource());
        }
        
        // detail_json 只保留最新：允许直接覆盖，但避免 newJson 为空把旧内容冲掉
        if (incoming.getDetailJson() != null && !incoming.getDetailJson().isBlank()) {
            existing.setDetailJson(incoming.getDetailJson());
        }
        
        // 命中次数 +1
        Integer hc = existing.getHitCount();
        existing.setHitCount(hc == null ? 2 : hc + 1);
        
        healthAlertMapper.updateById(existing);
        
        // 3) 升级推送：NEW 状态下 severity 从 1 升级到 2/3，补推送一次
        if (AlertStatus.NEW.name().equals(existing.getStatus()) && oldSev < 2 && mergedSev >= 2) {
            pushIfNeeded(existing);
        }
        
        return existing;
    }
    
    @Override
    public IPage<HealthAlert> page(Long elderId, String status, Integer minSeverity, int page, int size) {
        // 关键逻辑：分页保护
        Page<HealthAlert> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100));
        
        // 关键逻辑：默认口径（你要的）：status=NEW && severity>=2
        String st = (status == null || status.isBlank()) ? AlertStatus.NEW.name() : status;
        Integer ms = (minSeverity == null ? 2 : minSeverity);
        
        return healthAlertMapper.selectPage(p, new LambdaQueryWrapper<HealthAlert>()
                .eq(elderId != null, HealthAlert::getElderId, elderId)
                .eq(st != null && !st.isBlank(), HealthAlert::getStatus, st)
                .ge(ms != null && ms > 0, HealthAlert::getSeverity, ms)
                // 关键逻辑：持续告警排序应该按最后一次命中时间
                .orderByDesc(HealthAlert::getLastSeenTime)
                .orderByDesc(HealthAlert::getAlertTime));
    }
    
    @Override
    public HealthAlert getById(Long id) {
        return healthAlertMapper.selectById(id);
    }
    
    @Override
    public HealthAlert ack(Long id, String opBy) {
        return transition(id, AlertStatus.ACKED, opBy, null);
    }
    
    @Override
    public HealthAlert resolve(Long id, String opBy) {
        return transition(id, AlertStatus.RESOLVED, opBy, null);
    }
    
    @Override
    public HealthAlert ignore(Long id, String opBy, String reason) {
        return transition(id, AlertStatus.IGNORED, opBy, reason);
    }
    
    private HealthAlert transition(Long id, AlertStatus target, String opBy, String note) {
        HealthAlert a = healthAlertMapper.selectById(id);
        if (a == null) throw new IllegalArgumentException("alert not found: " + id);
        
        AlertStatus cur = AlertStatus.valueOf(Objects.requireNonNullElse(a.getStatus(), AlertStatus.NEW.name()));
        
        // 状态机：NEW->ACKED/IGNORED，ACKED->RESOLVED/IGNORED，其余不允许变化
        boolean ok = switch (cur) {
            case NEW -> (target == AlertStatus.ACKED || target == AlertStatus.IGNORED);
            case ACKED -> (target == AlertStatus.RESOLVED || target == AlertStatus.IGNORED);
            case RESOLVED, IGNORED -> false;
        };
        if (!ok) throw new IllegalStateException("invalid transition: " + cur + " -> " + target);
        
        String operator = (opBy == null || opBy.isBlank()) ? "UNKNOWN" : opBy;
        LocalDateTime now = LocalDateTime.now();
        
        // 关键逻辑：并发安全更新（WHERE id=? AND status=?）
        LambdaUpdateWrapper<HealthAlert> wrapper = new LambdaUpdateWrapper<HealthAlert>()
                .eq(HealthAlert::getId, id);
        if (a.getStatus() == null) {
            wrapper.isNull(HealthAlert::getStatus);
        } else {
            wrapper.eq(HealthAlert::getStatus, a.getStatus());
        }
        int updated = healthAlertMapper.update(null, wrapper
                .set(HealthAlert::getStatus, target.name())
                .set(HealthAlert::getOpBy, operator)
                .set(HealthAlert::getOpTime, now)
                .set(note != null && !note.isBlank(), HealthAlert::getOpNote, note));
        
        if (updated <= 0) {
            throw new IllegalStateException("状态已变化，请刷新后重试");
        }
        
        // 返回最新
        return healthAlertMapper.selectById(id);
    }
    
    @Override
    public void pushIfNeeded(HealthAlert alert) {
        // 只推 severity=2/3 且 status=NEW
        if (alert == null) return;
        if (alert.getSeverity() == null || alert.getSeverity() < 2) return;
        if (!AlertStatus.NEW.name().equals(alert.getStatus())) return;
        
        AlertMsg msg = getAlertMsg(alert);
        messagingTemplate.convertAndSend("/topic/elder/" + alert.getElderId() + "/alerts", msg);
    }
    
    private static AlertMsg getAlertMsg(HealthAlert alert) {
        AlertMsg msg = new AlertMsg();
        msg.setId(alert.getId());
        msg.setElderId(alert.getElderId());
        // 注意：这里仍然发 alert_time（首次发生），前端如要展示“最新命中时间”可用 lastSeenTime 额外字段扩展 AlertMsg
        msg.setAlertTime(alert.getAlertTime() != null ? alert.getAlertTime().toString() : null);
        msg.setLastSeenTime(alert.getLastSeenTime() != null ? alert.getLastSeenTime().toString() : null);
        msg.setAlertType(alert.getAlertType());
        msg.setSeverity(alert.getSeverity());
        msg.setSource(alert.getSource());
        msg.setStatus(alert.getStatus());
        
        msg.setTitle("健康告警(" + alert.getSeverity() + "级): " + alert.getAlertType());
        msg.setBrief(null);
        return msg;
    }
    
    @Override
    public long countNewSev2Plus(Long elderId) {
        return healthAlertMapper.countNewSev2Plus(elderId);
    }
    
    @Override
    public long countNewGlobal(int minSeverity) {
        return healthAlertMapper.countNewGlobal(Math.max(1, minSeverity));
    }
    
    @Override
    public int ackAllNewSev2Plus(Long elderId, String opBy) {
        if (opBy == null || opBy.isBlank()) opBy = "UNKNOWN";
        return healthAlertMapper.ackAllNewSev2Plus(elderId, opBy);
    }
}
