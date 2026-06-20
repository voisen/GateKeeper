package com.voisen.gatekeeper.service;

import reactor.netty.http.client.HttpClient;

/**
 * 网关 HTTP 客户端持有者接口，提供安全与忽略 SSL 校验两种上游连接客户端。
 */
public interface IGatewayHttpClientHolder {

    /**
     * 获取默认的安全 HTTP 客户端（正常 SSL 校验）。
     */
    HttpClient getSecureClient();

    /**
     * 获取忽略 SSL 证书校验的 HTTP 客户端。
     */
    HttpClient getInsecureClient();
}
