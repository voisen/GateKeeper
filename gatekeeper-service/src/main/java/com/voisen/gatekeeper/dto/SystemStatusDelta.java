package com.voisen.gatekeeper.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 系统状态 SSE 增量更新，仅包含相对上次推送发生变化的字段。
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SystemStatusDelta {

  private Long uptimeSeconds;
  private Double cpuUsagePercent;
  private Long memoryUsedBytes;
  private Long systemMemoryFreeBytes;
  private Double networkInKbps;
  private Double networkOutKbps;
  private List<DiskUsageInfo> disks;
  private List<MetricSample> metricsHistoryAppend;
}
