package com.bishe.mqtt.job;

import com.bishe.mqtt.mapper.HealthMetricMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * @Describe health_metric 过期清理任务：分批删除 + 限流保护
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Component
@RequiredArgsConstructor
public class HealthMetricCleanupJob {

    private final HealthMetricMapper healthMetricMapper;

    @Value("${health-metric.retention-days:30}")
    private int retentionDays;

    @Value("${health-metric.delete-batch-size:50000}")
    private int batchSize;

    @Value("${health-metric.delete-max-batches:50}")
    private int maxBatches;

    /**
     * 每天凌晨执行（默认 03:00），可通过 health-metric.cron 配置覆盖
     */
    @Scheduled(cron = "${health-metric.cron:0 0 3 * * ?}")
    public void cleanup() {
        LocalDateTime expireBefore = LocalDateTime.now().minusDays(retentionDays);

        int totalDeleted = 0;
        int batches = 0;

        while (batches < maxBatches) {
            int deleted = healthMetricMapper.deleteExpiredBatch(expireBefore, batchSize);
            totalDeleted += deleted;
            batches++;

            // 关键逻辑：这一批删完已经没有更多过期数据
            if (deleted <= 0) {
                break;
            }

            // 关键逻辑：短暂休眠，降低对线上写入/查询的冲击
            try {
                Thread.sleep(100);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println("【health_metric清理】expireBefore=" + expireBefore
                + ", batches=" + batches + ", totalDeleted=" + totalDeleted);
    }
}
