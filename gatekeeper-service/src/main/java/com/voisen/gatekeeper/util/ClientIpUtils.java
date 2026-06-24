package com.voisen.gatekeeper.util;

import org.springframework.http.server.reactive.ServerHttpRequest;

/**
 * 从反向代理或直连请求中解析客户端 IP（遵循全局系统设置）。
 */
public final class ClientIpUtils {

    private ClientIpUtils() {
    }

    public static String resolve(ServerHttpRequest request) {
        return ClientIpUtilsBridge.resolve(request);
    }
}
