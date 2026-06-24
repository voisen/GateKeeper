package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.dto.DiskUsageInfo;
import com.voisen.gatekeeper.dto.MetricSample;
import com.voisen.gatekeeper.dto.SystemStatusDelta;
import com.voisen.gatekeeper.dto.SystemStatusResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SystemStatusStreamSupportTest {

    @Test
    void computeDeltaIncludesOnlyChangedFields() {
        SystemStatusResponse previous = baseStatus()
                .cpuUsagePercent(10.0)
                .memoryUsedBytes(100L)
                .networkInKbps(50.0)
                .networkOutKbps(20.0)
                .disks(List.of(disk("C:\\", 1000L)))
                .metricsHistory(List.of(sample(1000L)))
                .build();
        SystemStatusResponse current = baseStatus()
                .uptimeSeconds(120L)
                .cpuUsagePercent(12.5)
                .memoryUsedBytes(120L)
                .networkInKbps(55.0)
                .networkOutKbps(20.0)
                .disks(List.of(disk("C:\\", 900L)))
                .metricsHistory(List.of(sample(1000L), sample(2000L)))
                .build();

        SystemStatusDelta delta = SystemStatusStreamSupport.computeDelta(previous, current);

        assertEquals(120L, delta.getUptimeSeconds());
        assertEquals(12.5, delta.getCpuUsagePercent());
        assertEquals(120L, delta.getMemoryUsedBytes());
        assertEquals(55.0, delta.getNetworkInKbps());
        assertNull(delta.getNetworkOutKbps());
        assertEquals(1, delta.getDisks().size());
        assertEquals(900L, delta.getDisks().getFirst().getFreeBytes());
        assertEquals(1, delta.getMetricsHistoryAppend().size());
        assertEquals(2000L, delta.getMetricsHistoryAppend().getFirst().getTimestampMillis());
    }

    private static SystemStatusResponse.SystemStatusResponseBuilder baseStatus() {
        return SystemStatusResponse.builder()
                .uptimeSeconds(60L)
                .startTimeMillis(1L)
                .cpuCores(4)
                .memoryMaxBytes(1024L)
                .systemMemoryTotalBytes(2048L)
                .systemMemoryFreeBytes(1024L)
                .metricsHistoryWindowSeconds(300L);
    }

    private static DiskUsageInfo disk(String mountPoint, long freeBytes) {
        return DiskUsageInfo.builder()
                .mountPoint(mountPoint)
                .label("disk")
                .totalBytes(10_000L)
                .freeBytes(freeBytes)
                .build();
    }

    private static MetricSample sample(long timestampMillis) {
        return MetricSample.builder()
                .timestampMillis(timestampMillis)
                .cpuUsagePercent(1.0)
                .jvmMemoryPercent(2.0)
                .systemMemoryPercent(3.0)
                .networkInKbps(4.0)
                .networkOutKbps(5.0)
                .build();
    }
}
