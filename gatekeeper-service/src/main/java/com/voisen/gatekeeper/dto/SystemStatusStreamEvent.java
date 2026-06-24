package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 系统状态 SSE 推送事件：首次全量快照，后续增量更新。
 */
@Data
@Builder
public class SystemStatusStreamEvent {

  private boolean full;
  private SystemStatusResponse snapshot;
  private SystemStatusDelta delta;

  public static SystemStatusStreamEvent full(SystemStatusResponse snapshot) {
    return SystemStatusStreamEvent.builder().full(true).snapshot(snapshot).build();
  }

  public static SystemStatusStreamEvent delta(SystemStatusDelta delta) {
    return SystemStatusStreamEvent.builder().full(false).delta(delta).build();
  }
}
