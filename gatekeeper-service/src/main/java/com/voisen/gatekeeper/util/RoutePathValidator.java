package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.enums.PathMatchType;
import org.springframework.util.StringUtils;

import java.util.List;

public final class RoutePathValidator {

    private RoutePathValidator() {
    }

    public static void validateRoutePath(String pathPattern) {
        validateRoutePath(pathPattern, PathMatchType.PREFIX);
    }

    public static void validateRoutePath(String pathPattern, String pathMatchType) {
        PathMatchType matchType = parseMatchType(pathMatchType);
        validateRoutePath(pathPattern, matchType);
    }

    public static void validateRoutePath(String pathPattern, PathMatchType matchType) {
        PathPatternUtils.validatePattern(pathPattern, matchType);
        assertNotAdminPath(pathPattern, "pathPattern");
    }

    private static PathMatchType parseMatchType(String value) {
        if (!StringUtils.hasText(value)) {
            return PathMatchType.PREFIX;
        }
        try {
            return PathMatchType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid pathMatchType: " + value);
        }
    }

    public static void validateAuthExcludePaths(List<String> excludePaths) {
        if (excludePaths == null) {
            return;
        }
        for (String path : excludePaths) {
            assertNotAdminPath(path, "authExcludePaths");
        }
    }

    private static void assertNotAdminPath(String path, String field) {
        String normalized = normalize(path);
        String prefix = GatewayConstants.ADMIN_PATH_PREFIX;
        if (normalized.equals(prefix) || normalized.startsWith(prefix + "/")) {
            throw new IllegalArgumentException(
                    field + " cannot use " + prefix + " prefix: " + path);
        }
    }

    private static String normalize(String path) {
        String trimmed = path.trim();
        return trimmed.startsWith("/") ? trimmed : "/" + trimmed;
    }
}
