package com.voisen.gatekeeper.support;

import com.voisen.gatekeeper.enums.ClientIpSourceMode;
import com.voisen.gatekeeper.model.ClientIpSourceConfig;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 按全局系统设置解析客户端 IP，供管理端与网关转发链路共用。
 */
@Component
public class ClientIpResolver {

    private volatile ClientIpSourceConfig config = ClientIpSourceConfig.remoteDefault();

    public void updateConfig(ClientIpSourceConfig config) {
        this.config = config == null ? ClientIpSourceConfig.remoteDefault() : config;
    }

    public String resolve(ServerHttpRequest request) {
        ClientIpSourceConfig current = config;
        if (current.getMode() == ClientIpSourceMode.HEADER) {
            String fromHeaders = resolveFromHeaders(request, current.getHeaderNames());
            if (StringUtils.hasText(fromHeaders)) {
                return fromHeaders;
            }
        }
        return resolveRemote(request);
    }

    static String resolveFromHeaders(ServerHttpRequest request, List<String> headerNames) {
        if (headerNames == null || headerNames.isEmpty()) {
            return null;
        }
        for (String headerName : headerNames) {
            if (!StringUtils.hasText(headerName)) {
                continue;
            }
            String value = request.getHeaders().getFirst(headerName.trim());
            String ip = extractIp(value);
            if (StringUtils.hasText(ip)) {
                return ip;
            }
        }
        return null;
    }

    static String extractIp(String value) {
        if (!StringUtils.hasText(value) || "unknown".equalsIgnoreCase(value)) {
            return null;
        }
        return value.split(",")[0].trim();
    }

    public static String resolveRemote(ServerHttpRequest request) {
        if (request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }
}
