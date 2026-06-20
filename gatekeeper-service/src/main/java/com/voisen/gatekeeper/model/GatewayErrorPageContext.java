package com.voisen.gatekeeper.model;

/**
 * 网关错误页渲染上下文。
 */
public record GatewayErrorPageContext(
        int statusCode,
        String requestPath,
        String title,
        String message,
        String categoryLabel,
        boolean clientError
) {
}
