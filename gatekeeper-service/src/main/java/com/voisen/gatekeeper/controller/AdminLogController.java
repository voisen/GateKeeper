package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.AdminLoginLogResponse;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.LogFileInfo;
import com.voisen.gatekeeper.dto.LogStreamEvent;
import com.voisen.gatekeeper.logging.LiveLogPublisher;
import com.voisen.gatekeeper.service.IAdminLoginLogService;
import com.voisen.gatekeeper.service.ILogFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 管理端日志接口：实时流、登录日志、文件下载。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/logs")
@RequiredArgsConstructor
public class AdminLogController {

    private final LiveLogPublisher liveLogPublisher;
    private final IAdminLoginLogService loginLogService;
    private final ILogFileService logFileService;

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

    @GetMapping("/login")
    public ApiResult<List<AdminLoginLogResponse>> loginLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) Boolean success) {
        return ApiResult.ok(loginLogService.listLogs(page, size, success));
    }

    @GetMapping("/files")
    public ApiResult<List<LogFileInfo>> listFiles() {
        return ApiResult.ok(logFileService.listLogFiles());
    }

    @GetMapping("/files/{filename}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable String filename) {
        Resource resource = logFileService.loadLogFile(filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}
