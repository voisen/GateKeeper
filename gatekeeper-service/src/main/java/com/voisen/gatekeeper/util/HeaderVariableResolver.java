package com.voisen.gatekeeper.util;

import org.springframework.cloud.gateway.route.Route;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

public final class HeaderVariableResolver {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\$\\{([a-zA-Z0-9_]+)}");

    private HeaderVariableResolver() {
    }

    public static String resolve(String template, ServerWebExchange exchange) {
        if (!StringUtils.hasText(template) || !template.contains("${")) {
            return template;
        }
        Map<String, String> variables = buildVariables(exchange);
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = variables.getOrDefault(name, "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static Map<String, String> buildVariables(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        Map<String, String> vars = new LinkedHashMap<>();
        String path = request.getURI().getRawPath() == null ? "" : request.getURI().getRawPath();
        String query = request.getURI().getRawQuery();
        String requestUri = query == null || query.isBlank() ? path : path + "?" + query;

        vars.put("client_ip", resolveClientIp(request));
        vars.put("remote_addr", vars.get("client_ip"));
        vars.put("host", request.getHeaders().getFirst("Host") == null ? "" : request.getHeaders().getFirst("Host"));
        vars.put("path", path);
        vars.put("method", request.getMethod() == null ? "" : request.getMethod().name());
        vars.put("scheme", request.getURI().getScheme() == null ? "" : request.getURI().getScheme());
        vars.put("request_uri", requestUri);
        vars.put("user_agent", nullToEmpty(request.getHeaders().getFirst("User-Agent")));
        Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
        vars.put("route_id", route == null ? "" : route.getId());
        return vars;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String resolveClientIp(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeaders().getFirst("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        InetSocketAddress remote = request.getRemoteAddress();
        if (remote == null || remote.getAddress() == null) {
            return "";
        }
        return remote.getAddress().getHostAddress();
    }
}
