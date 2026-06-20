package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.service.IGatewayErrorPageRenderer;
import com.voisen.gatekeeper.util.ErrorCodeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 网关错误页展示接口，状态码由路径参数提供。
 */
@RestController
@RequiredArgsConstructor
public class GatewayErrorPageController {

    private final IGatewayErrorPageRenderer errorPageRenderer;

    @GetMapping(value = ErrorCodeUtils.ERROR_PAGE_PREFIX + "{code}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<byte[]> render(@PathVariable String code) {
        int statusCode = ErrorCodeUtils.resolveDisplayStatusCode(code);
        byte[] html = errorPageRenderer.render(statusCode, null);
        return ResponseEntity.status(statusCode)
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }
}
