package com.voisen.gatekeeper.util;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;

/**
 * 从反向代理或直连请求中解析客户端 IP。
 */
public final class ClientIpUtils {

    private static final String[] IP_HEADERS = {
            "X-Forwarded-For",
            "X-Real-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP"
    };

    private ClientIpUtils() {
    }

    public static String resolve(ServerHttpRequest request) {
//        for (String header : IP_HEADERS) {
//            String value = request.getHeaders().getFirst(header);
//            if (!StringUtils.hasText(value) || "unknown".equalsIgnoreCase(value)) {
//                continue;
//            }
//            String ip = value.split(",")[0].trim();
//            if (StringUtils.hasText(ip)) {
//                return ip;
//            }
//        }
        if (request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }
}
