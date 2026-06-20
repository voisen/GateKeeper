package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.constant.GatewayConstants;

import java.util.List;

public final class RoutePathValidator {

    private RoutePathValidator() {
    }

    public static void validateRoutePath(String pathPattern) {
        if (pathPattern == null || pathPattern.isBlank()) {
            throw new IllegalArgumentException("pathPattern must not be blank");
        }
        assertNotAdminPath(pathPattern, "pathPattern");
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
