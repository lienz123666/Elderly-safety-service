package com.bishe.mqtt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bishe.mqtt.domain.entity.HealthMetric;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;

/**
 * @Describe HealthMetricMapper
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Mapper
public interface HealthMetricMapper extends BaseMapper<HealthMetric> {

    /**
     * @Describe 分批删除过期数据（用主键子查询，避免长事务一次删太多）
     * @CreateTime 2025-12-20
     * @Author Lez
     */
    @Delete("""
        DELETE FROM health_metric
        WHERE id IN (
            SELECT id FROM (
                SELECT id
                FROM health_metric
                WHERE metric_time < #{expireBefore}
                ORDER BY metric_time ASC
                LIMIT #{limit}
            ) t
        )
        """)
    int deleteExpiredBatch(@Param("expireBefore") LocalDateTime expireBefore,
                           @Param("limit") int limit);
}
