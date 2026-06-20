package com.voisen.gatekeeper.dto;

import lombok.Builder;

/**
 * 实时日志 SSE 推送条目。
 */
@Builder
public record LogStreamEvent(
        long timestamp,
        String level,
        String logger,
        String message
) {
}
