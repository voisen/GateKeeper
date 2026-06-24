package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.config.GatewayMonitorProperties;
import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.SystemStatusResponse;
import com.voisen.gatekeeper.dto.SystemStatusStreamEvent;
import com.voisen.gatekeeper.service.ISystemMonitorService;
import com.voisen.gatekeeper.util.SystemStatusStreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 管理后台系统监控接口，提供运行时状态快照与 SSE 实时推送。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/system")
@RequiredArgsConstructor
public class AdminSystemController {

    private final ISystemMonitorService systemMonitorService;
    private final GatewayMonitorProperties monitorProperties;

    /**
     * 获取当前系统运行状态快照。
     */
    @GetMapping("/status")
    public ApiResult<SystemStatusResponse> status() {
        return ApiResult.ok(systemMonitorService.getStatus());
    }

    /**
     * 通过 SSE 推送后台已采集的系统状态（只读缓存，多人连接不会重复采集）。
     * 每个连接首次推送全量快照，后续仅推送变化字段的增量更新。
     */
    @GetMapping(value = "/status/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<ApiResult<SystemStatusStreamEvent>>> streamStatus() {
        return Flux.defer(() -> {
            AtomicReference<SystemStatusResponse> lastSent = new AtomicReference<>();
            return Flux.interval(Duration.ZERO, monitorProperties.getSampleInterval())
                    .map(tick -> {
                        SystemStatusResponse current = systemMonitorService.getStatus();
                        SystemStatusResponse previous = lastSent.get();
                        boolean isFirst = previous == null;
                        SystemStatusStreamEvent event = isFirst
                                ? SystemStatusStreamEvent.full(current)
                                : SystemStatusStreamEvent.delta(
                                        SystemStatusStreamSupport.computeDelta(previous, current));
                        lastSent.set(current);
                        return ServerSentEvent.<ApiResult<SystemStatusStreamEvent>>builder()
                                .event(isFirst ? "status-full" : "status-delta")
                                .data(ApiResult.ok(event))
                                .build();
                    });
        }).onBackpressureLatest();
    }
}
