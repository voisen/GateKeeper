package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.constant.GatewayConstants;

import java.util.Locale;
import java.util.Set;

/**
 * 管理端静态资源路径识别。仅放行真实静态文件，不做 SPA fallback。
 */
public final class AdminStaticResourceUtils {

    private static final String ADMIN_UI_PREFIX = GatewayConstants.ADMIN_PATH_PREFIX + "/";

    private static final Set<String> STATIC_EXTENSIONS = Set.of(
            ".html", ".js", ".css", ".svg", ".png", ".jpg", ".jpeg", ".gif", ".webp",
            ".ico", ".woff", ".woff2", ".ttf", ".map", ".json"
    );

    private static final Set<String> EXACT_STATIC_PATHS = Set.of(
            GatewayConstants.ADMIN_PATH_PREFIX,
            GatewayConstants.ADMIN_PATH_PREFIX + "/",
            GatewayConstants.ADMIN_PATH_PREFIX + "/index.html"
    );

    private AdminStaticResourceUtils() {
    }

    public static boolean isStaticResource(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized = normalize(path);
        if (EXACT_STATIC_PATHS.contains(normalized)) {
            return true;
        }
        if (!normalized.startsWith(ADMIN_UI_PREFIX)) {
            return false;
        }
        if (isApiPath(normalized)) {
            return false;
        }
        int dot = normalized.lastIndexOf('.');
        if (dot <= normalized.lastIndexOf('/')) {
            return false;
        }
        String ext = normalized.substring(dot).toLowerCase(Locale.ROOT);
        return STATIC_EXTENSIONS.contains(ext);
    }

    private static boolean isApiPath(String path) {
        String suffix = path.substring(GatewayConstants.ADMIN_PATH_PREFIX.length());
        return suffix.startsWith("/auth")
                || suffix.startsWith("/setup")
                || suffix.startsWith("/routes")
                || suffix.startsWith("/users")
                || suffix.startsWith("/system")
                || suffix.startsWith("/error-config")
                || suffix.startsWith("/logs");
    }

    private static String normalize(String path) {
        if (path.length() > 1 && path.endsWith("/")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }
}
