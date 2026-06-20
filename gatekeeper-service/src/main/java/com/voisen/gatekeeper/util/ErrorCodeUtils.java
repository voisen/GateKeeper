package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.constant.GatewayConstants;
import org.springframework.util.StringUtils;

/**
 * 错误码分类工具，支持 4xx/5xx 及 40x/50x 别名。
 */
public final class ErrorCodeUtils {

    public static final String ERROR_PAGE_PREFIX = GatewayConstants.ADMIN_PATH_PREFIX + "/error/";
    public static final String CATEGORY_4XX = "4xx";
    public static final String CATEGORY_5XX = "5xx";
    public static final String DEFAULT_4XX_PAGE = ERROR_PAGE_PREFIX + CATEGORY_4XX;
    public static final String DEFAULT_5XX_PAGE = ERROR_PAGE_PREFIX + CATEGORY_5XX;

    private static final String LEGACY_GATEWAY_ERROR_PREFIX = "/gateway-error/";
    private static final String LEGACY_HTML_PREFIX = "/error/";

    private ErrorCodeUtils() {
    }

    public static String normalizeCategory(String code) {
        if (!StringUtils.hasText(code)) {
            return code;
        }
        return switch (code.trim().toLowerCase()) {
            case "40x", "4xx" -> CATEGORY_4XX;
            case "50x", "5xx" -> CATEGORY_5XX;
            default -> code.trim();
        };
    }

    public static boolean isCategoryCode(String code) {
        String normalized = normalizeCategory(code);
        return CATEGORY_4XX.equals(normalized) || CATEGORY_5XX.equals(normalized);
    }

    public static int resolveDisplayStatusCode(String code) {
        if (!StringUtils.hasText(code)) {
            return 500;
        }
        String normalized = normalizeCategory(code);
        if (CATEGORY_4XX.equals(normalized)) {
            return 404;
        }
        if (CATEGORY_5XX.equals(normalized)) {
            return 502;
        }
        try {
            int statusCode = Integer.parseInt(normalized);
            if (statusCode >= 400 && statusCode <= 599) {
                return statusCode;
            }
        } catch (NumberFormatException ignored) {
            // fall through
        }
        return 500;
    }

    public static boolean shouldRenderInternally(String pageUrl) {
        if (!StringUtils.hasText(pageUrl)) {
            return true;
        }
        String trimmed = pageUrl.trim();
        if (trimmed.startsWith(ERROR_PAGE_PREFIX)) {
            return true;
        }
        if (trimmed.startsWith(LEGACY_GATEWAY_ERROR_PREFIX)) {
            return true;
        }
        return DEFAULT_4XX_PAGE.equals(trimmed)
                || DEFAULT_5XX_PAGE.equals(trimmed)
                || trimmed.startsWith(LEGACY_HTML_PREFIX) && trimmed.endsWith(".html");
    }
}
