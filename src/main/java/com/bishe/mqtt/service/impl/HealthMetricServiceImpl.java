package com.bishe.mqtt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.bishe.mqtt.domain.entity.HealthMetric;
import com.bishe.mqtt.mapper.HealthMetricMapper;
import com.bishe.mqtt.service.HealthMetricService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @Describe 测量数据服务实现
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Service
@RequiredArgsConstructor
public class HealthMetricServiceImpl implements HealthMetricService {

    private final HealthMetricMapper healthMetricMapper;

    @Override
    public void saveMetric(HealthMetric metric) {
        healthMetricMapper.insert(metric);
    }

    @Override
    public List<Long> findActiveElderIds(LocalDateTime from) {
        List<Object> objs = healthMetricMapper.selectObjs(
                new QueryWrapper<HealthMetric>()
                        .select("distinct elder_id")
                        .ge("metric_time", from)
        );
        List<Long> ids = new ArrayList<>();
        for (Object o : objs) ids.add(((Number) o).longValue());
        return ids;
    }

    @Override
    public List<HealthMetric> findWindowMetrics(Long elderId, LocalDateTime from) {
        return healthMetricMapper.selectList(new LambdaQueryWrapper<HealthMetric>()
                .eq(HealthMetric::getElderId, elderId)
                .ge(HealthMetric::getMetricTime, from)
                .orderByAsc(HealthMetric::getMetricTime));
    }
    
    @Override
    public List<HealthMetric> recentMetrics(Long elderId, int seconds) {
        LocalDateTime from = LocalDateTime.now().minusSeconds(seconds);
        return healthMetricMapper.selectList(new LambdaQueryWrapper<HealthMetric>()
                .eq(HealthMetric::getElderId, elderId)
                .ge(HealthMetric::getMetricTime, from)
                .orderByAsc(HealthMetric::getMetricTime));
    }
    @Override
    public List<HealthMetric> rangeMetrics(Long elderId, LocalDateTime from, LocalDateTime to) {
        return healthMetricMapper.selectList(new LambdaQueryWrapper<HealthMetric>()
                .eq(HealthMetric::getElderId, elderId)
                .between(HealthMetric::getMetricTime, from, to)
                .orderByAsc(HealthMetric::getMetricTime));
    }
    
}
