package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.model.GatewayErrorPageContext;

/**
 * 网关错误页 HTML 渲染服务。
 */
public interface IGatewayErrorPageRenderer {

    /**
     * 根据 HTTP 状态码渲染错误页 HTML。
     */
    byte[] render(int statusCode, String requestPath);

    /**
     * 根据上下文渲染错误页 HTML。
     */
    byte[] render(GatewayErrorPageContext context);

    /**
     * 解析状态码对应的展示上下文。
     */
    GatewayErrorPageContext buildContext(int statusCode, String requestPath);
}
