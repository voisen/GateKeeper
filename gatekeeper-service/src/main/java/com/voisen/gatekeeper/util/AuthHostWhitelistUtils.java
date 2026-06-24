package com.voisen.gatekeeper.util;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 认证豁免白名单：命中白名单的请求跳过上游认证。
 * 同时匹配请求 Host 与客户端 IP（含 X-Forwarded-For 等代理头）。
 */
public final class AuthHostWhitelistUtils {

    private AuthHostWhitelistUtils() {
    }

    public static String resolveHost(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-Host");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String host = request.getHeaders().getFirst(HttpHeaders.HOST);
        return StringUtils.hasText(host) ? host.trim() : null;
    }

    public static String resolveClientIp(ServerHttpRequest request) {
        String clientIp = ClientIpUtils.resolve(request);
        return StringUtils.hasText(clientIp) && !"unknown".equalsIgnoreCase(clientIp)
                ? normalizeHost(clientIp)
                : null;
    }

    /**
     * 是否应跳过认证。白名单为空时表示全部请求都需要认证。
     */
    public static boolean shouldBypassAuth(List<String> whitelist, ServerHttpRequest request) {
        if (whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        String host = resolveHost(request);
        if (matchesAny(whitelist, host)) {
            return true;
        }
        return matchesAny(whitelist, resolveClientIp(request));
    }

    /**
     * 按单个 Host/IP 值判断是否命中白名单（测试与复用）。
     */
    public static boolean shouldBypassAuth(List<String> whitelist, String hostOrIp) {
        if (whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        return matchesAny(whitelist, hostOrIp);
    }

    private static boolean matchesAny(List<String> whitelist, String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String normalized = normalizeHost(value);
        for (String entry : whitelist) {
            if (!StringUtils.hasText(entry)) {
                continue;
            }
            if (matches(normalized, entry.trim())) {
                return true;
            }
        }
        return false;
    }

    static String normalizeHost(String host) {
        String value = host.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("[") && value.contains("]")) {
            int end = value.indexOf(']');
            return value.substring(0, end + 1);
        }
        int colon = value.indexOf(':');
        if (colon > 0) {
            return value.substring(0, colon);
        }
        return value;
    }

    private static boolean matches(String host, String pattern) {
        String normalizedPattern = pattern.trim().toLowerCase(Locale.ROOT);
        if (normalizedPattern.contains("*")) {
            return Pattern.compile(toRegex(normalizedPattern)).matcher(host).matches();
        }
        return host.equals(normalizeHost(normalizedPattern));
    }

    private static String toRegex(String pattern) {
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch == '*') {
                regex.append(".*");
            } else if (".[]{}()+-^$|?\\".indexOf(ch) >= 0) {
                regex.append('\\').append(ch);
            } else {
                regex.append(ch);
            }
        }
        regex.append('$');
        return regex.toString();
    }
}
