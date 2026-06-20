package com.voisen.gatekeeper.util;

import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 路由鉴权路径匹配：免登录路径与登录页自动豁免。
 */
public final class RouteAuthPathUtils {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private RouteAuthPathUtils() {
    }

    public static boolean isAuthExcluded(String requestPath, List<String> excludePaths, String loginUrl) {
        if (matchesAnyExcludePattern(requestPath, excludePaths)) {
            return true;
        }
        return isAutoExcludedLoginPath(requestPath, loginUrl);
    }

    public static boolean isAutoExcludedLoginPath(String requestPath, String loginUrl) {
        if (!StringUtils.hasText(loginUrl) || isAbsoluteUrl(loginUrl)) {
            return false;
        }
        String loginPath = extractRelativePath(loginUrl);
        if (loginPath == null) {
            return false;
        }
        return exactPathMatch(normalizePath(requestPath), loginPath);
    }

    public static boolean matchesAnyExcludePattern(String requestPath, List<String> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return false;
        }
        String normalizedPath = normalizePath(requestPath);
        for (String pattern : patterns) {
            if (!StringUtils.hasText(pattern)) {
                continue;
            }
            if (matchesExcludePattern(normalizedPath, pattern.trim())) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesExcludePattern(String requestPath, String pattern) {
        String normalizedPath = normalizePath(requestPath);
        String normalizedPattern = normalizePath(pattern);
        if (containsWildcard(normalizedPattern)) {
            return MATCHER.match(normalizedPattern, normalizedPath);
        }
        return exactPathMatch(normalizedPath, normalizedPattern);
    }

    public static boolean isAbsoluteUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return false;
        }
        String trimmed = url.trim().toLowerCase();
        return trimmed.startsWith("http://") || trimmed.startsWith("https://");
    }

    public static String extractRelativePath(String url) {
        if (!StringUtils.hasText(url) || isAbsoluteUrl(url)) {
            return null;
        }
        String path = url.trim();
        int queryIdx = path.indexOf('?');
        if (queryIdx >= 0) {
            path = path.substring(0, queryIdx);
        }
        int fragmentIdx = path.indexOf('#');
        if (fragmentIdx >= 0) {
            path = path.substring(0, fragmentIdx);
        }
        if (path.isBlank()) {
            return null;
        }
        return normalizePath(path);
    }

    static String normalizePath(String path) {
        if (!StringUtils.hasText(path)) {
            return "/";
        }
        String normalized = path.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static boolean exactPathMatch(String requestPath, String patternPath) {
        return normalizePath(requestPath).equals(normalizePath(patternPath));
    }

    private static boolean containsWildcard(String pattern) {
        return pattern.contains("*") || pattern.contains("?");
    }
}
