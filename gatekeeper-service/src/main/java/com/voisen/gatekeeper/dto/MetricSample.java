package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 系统监控指标历史采样点。
 */
@Data
@Builder
public class MetricSample {

    /** 采样时间戳（毫秒） */
    private long timestampMillis;
    /** CPU 使用率 0-100，不可用时为 -1 */
    private double cpuUsagePercent;
    /** JVM 堆内存使用率 0-100 */
    private double jvmMemoryPercent;
    /** 物理内存使用率 0-100，不可用时为 -1 */
    private double systemMemoryPercent;
    /** 入网速率 Kbps，不可用时为 -1 */
    private double networkInKbps;
    /** 出网速率 Kbps，不可用时为 -1 */
    private double networkOutKbps;
}
