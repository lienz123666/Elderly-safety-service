package com.bishe.mqtt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bishe.mqtt.domain.entity.HealthAlert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface HealthAlertMapper extends BaseMapper<HealthAlert> {
    
    @Select("""
        SELECT COUNT(1)
        FROM health_alert
        WHERE elder_id = #{elderId}
          AND status = 'NEW'
          AND severity >= 2
        """)
    long countNewSev2Plus(@Param("elderId") Long elderId);
    
    @Select("""
        SELECT COUNT(1)
        FROM health_alert
        WHERE status = 'NEW'
          AND severity >= #{minSeverity}
        """)
    long countNewGlobal(@Param("minSeverity") int minSeverity);
    
    @Update("""
        UPDATE health_alert
        SET status = 'ACKED',
            op_by = #{opBy},
            op_time = NOW(3)
        WHERE elder_id = #{elderId}
          AND status = 'NEW'
          AND severity >= 2
        """)
    int ackAllNewSev2Plus(@Param("elderId") Long elderId, @Param("opBy") String opBy);
}
