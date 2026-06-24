package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.dto.DiskUsageInfo;
import com.voisen.gatekeeper.dto.MetricSample;
import com.voisen.gatekeeper.dto.SystemStatusDelta;
import com.voisen.gatekeeper.dto.SystemStatusResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统状态 SSE 全量/增量转换辅助。
 */
public final class SystemStatusStreamSupport {

  private SystemStatusStreamSupport() {
  }

  public static SystemStatusDelta computeDelta(SystemStatusResponse previous, SystemStatusResponse current) {
    SystemStatusDelta.SystemStatusDeltaBuilder builder = SystemStatusDelta.builder();

    if (previous.getUptimeSeconds() != current.getUptimeSeconds()) {
      builder.uptimeSeconds(current.getUptimeSeconds());
    }
    if (Double.compare(previous.getCpuUsagePercent(), current.getCpuUsagePercent()) != 0) {
      builder.cpuUsagePercent(current.getCpuUsagePercent());
    }
    if (previous.getMemoryUsedBytes() != current.getMemoryUsedBytes()) {
      builder.memoryUsedBytes(current.getMemoryUsedBytes());
    }
    if (previous.getSystemMemoryFreeBytes() != current.getSystemMemoryFreeBytes()) {
      builder.systemMemoryFreeBytes(current.getSystemMemoryFreeBytes());
    }
    if (Double.compare(previous.getNetworkInKbps(), current.getNetworkInKbps()) != 0) {
      builder.networkInKbps(current.getNetworkInKbps());
    }
    if (Double.compare(previous.getNetworkOutKbps(), current.getNetworkOutKbps()) != 0) {
      builder.networkOutKbps(current.getNetworkOutKbps());
    }

    List<DiskUsageInfo> diskDeltas = computeDiskDeltas(previous.getDisks(), current.getDisks());
    if (!diskDeltas.isEmpty()) {
      builder.disks(diskDeltas);
    }

    List<MetricSample> metricsAppend = computeMetricsAppend(previous.getMetricsHistory(), current.getMetricsHistory());
    if (!metricsAppend.isEmpty()) {
      builder.metricsHistoryAppend(metricsAppend);
    }

    return builder.build();
  }

  private static List<DiskUsageInfo> computeDiskDeltas(List<DiskUsageInfo> previous, List<DiskUsageInfo> current) {
    if (current == null || current.isEmpty()) {
      return List.of();
    }
    Map<String, Long> previousFreeBytes = new HashMap<>();
    if (previous != null) {
      for (DiskUsageInfo disk : previous) {
        previousFreeBytes.put(disk.getMountPoint(), disk.getFreeBytes());
      }
    }

    List<DiskUsageInfo> changed = new ArrayList<>();
    for (DiskUsageInfo disk : current) {
      Long previousFree = previousFreeBytes.get(disk.getMountPoint());
      if (previousFree == null || previousFree != disk.getFreeBytes()) {
        changed.add(disk);
      }
    }
    return changed;
  }

  private static List<MetricSample> computeMetricsAppend(List<MetricSample> previous, List<MetricSample> current) {
    if (current == null || current.isEmpty()) {
      return List.of();
    }

    long lastTimestamp = 0L;
    if (previous != null) {
      for (MetricSample sample : previous) {
        lastTimestamp = Math.max(lastTimestamp, sample.getTimestampMillis());
      }
    }

    List<MetricSample> append = new ArrayList<>();
    for (MetricSample sample : current) {
      if (sample.getTimestampMillis() > lastTimestamp) {
        append.add(sample);
      }
    }
    return append;
  }
}
