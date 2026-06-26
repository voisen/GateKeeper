package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.enums.PathMatchType;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * 路径匹配规则校验与 nginx 风格说明工具。
 */
public final class PathPatternUtils {

    private PathPatternUtils() {
    }

    public static String normalizePath(String path) {
        if (!StringUtils.hasText(path)) {
            return path;
        }
        String trimmed = path.trim();
        return trimmed.startsWith("/") ? trimmed : "/" + trimmed;
    }

    public static boolean isRootPath(String pathPattern) {
        if (!StringUtils.hasText(pathPattern)) {
            return false;
        }
        String normalized = normalizePath(pathPattern);
        return "/".equals(normalized) || "/**".equals(normalized);
    }

    public static void validatePattern(String pathPattern, PathMatchType matchType) {
        if (!StringUtils.hasText(pathPattern)) {
            throw new IllegalArgumentException("pathPattern must not be blank");
        }
        String pattern = pathPattern.trim();
        switch (matchType) {
            case REGEX, REGEX_IGNORE_CASE -> {
                int flags = matchType == PathMatchType.REGEX_IGNORE_CASE ? Pattern.CASE_INSENSITIVE : 0;
                try {
                    Pattern.compile(pattern, flags);
                } catch (PatternSyntaxException e) {
                    throw new IllegalArgumentException("Invalid regex pathPattern: " + e.getMessage());
                }
            }
            case EXACT, PREFIX, PREFIX_PRIORITY -> {
                if (!pattern.startsWith("/")) {
                    throw new IllegalArgumentException("pathPattern must start with '/' for " + matchType);
                }
            }
            default -> throw new IllegalArgumentException("Unsupported path match type: " + matchType);
        }
    }

    public static boolean matches(String requestPath, String pathPattern, PathMatchType matchType) {
        if (!StringUtils.hasText(requestPath) || !StringUtils.hasText(pathPattern)) {
            return false;
        }
        String path = requestPath;
        String pattern = pathPattern.trim();
        return switch (matchType) {
            case EXACT -> path.equals(normalizePath(pattern));
            case PREFIX, PREFIX_PRIORITY -> nginxPrefixMatch(path, pattern);
            case REGEX -> regexMatch(path, pattern, false);
            case REGEX_IGNORE_CASE -> regexMatch(path, pattern, true);
        };
    }

    private static boolean nginxPrefixMatch(String path, String prefix) {
        String normalized = normalizePath(prefix);
        return path.equals(normalized) || path.startsWith(normalized);
    }

    private static boolean regexMatch(String path, String regex, boolean ignoreCase) {
        int flags = ignoreCase ? Pattern.CASE_INSENSITIVE : 0;
        return Pattern.compile(regex, flags).matcher(path).find();
    }
}
