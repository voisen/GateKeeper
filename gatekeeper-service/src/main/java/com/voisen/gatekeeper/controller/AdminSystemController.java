package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.config.GatewayMonitorProperties;
import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.SystemStatusResponse;
import com.voisen.gatekeeper.service.ISystemMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;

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
     */
    @GetMapping(value = "/status/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<ApiResult<SystemStatusResponse>>> streamStatus() {
        return Flux.interval(Duration.ZERO, monitorProperties.getSampleInterval())
                .map(tick -> ServerSentEvent.<ApiResult<SystemStatusResponse>>builder()
                        .event("status")
                        .data(ApiResult.ok(systemMonitorService.getStatus()))
                        .build())
                .onBackpressureLatest();
    }
}
