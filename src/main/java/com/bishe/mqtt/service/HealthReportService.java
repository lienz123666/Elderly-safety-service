package com.bishe.mqtt.service;

import com.bishe.mqtt.domain.dto.HealthReportDto;
import jakarta.validation.Valid;

/**
 * @Describe
 * @CreateTime 2025/12/10 17:10
 * @Author Lez
 */
public interface HealthReportService {

String getHealthReport( HealthReportDto reportDto);
}
