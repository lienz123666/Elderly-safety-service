package com.bishe.mqtt.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Describe 60秒窗口摘要（约30条/分钟）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Data
public class WindowSummary {
    private Long elderId;
    private Integer age;
    private String gender;

    private LocalDateTime from;
    private LocalDateTime to;

    // quality
    private Integer points;
    private Integer expected;      // 30
    private Double missingRate;

    // heart
    private Integer heartMin;
    private Integer heartMax;
    private Double heartAvg;
    private Integer heartFirst;
    private Integer heartLast;
    private Integer heartRange;
    private Double heartSlope;     // (last-first)/60

    // breath
    private Integer breathMin;
    private Integer breathMax;
    private Double breathAvg;
    private Integer breathFirst;
    private Integer breathLast;
    private Integer breathRange;
    private Double breathSlope;

    // move
    private Integer moveMax;
    private Double moveAvg;
    private Double moveOver10Ratio;
    private Integer moveChanges;

    // context
    private String contextDominant; // "站立"/"躺下"/null
    private Integer contextSwitches;
}
