package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.LogStreamEvent;
import com.voisen.gatekeeper.logging.LiveLogPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * 管理端实时日志 SSE 接口。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/logs")
@RequiredArgsConstructor
public class AdminLogController {

    private final LiveLogPublisher liveLogPublisher;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<ApiResult<LogStreamEvent>>> stream(
            @RequestParam(required = false, defaultValue = "all") String logger,
            @RequestParam(required = false, defaultValue = "all") String level,
            @RequestParam(required = false, defaultValue = "true") boolean replay) {
        return liveLogPublisher.stream(logger, level, replay)
                .map(event -> ServerSentEvent.<ApiResult<LogStreamEvent>>builder()
                        .event("log")
                        .data(ApiResult.ok(event))
                        .build())
                .onBackpressureLatest();
    }
}
