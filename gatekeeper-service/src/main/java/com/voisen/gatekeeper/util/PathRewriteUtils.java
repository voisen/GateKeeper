package com.voisen.gatekeeper.util;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

public final class PathRewriteUtils {

    private PathRewriteUtils() {
    }

    public static String rewritePath(String path, String regex, String replacement) {
        if (!StringUtils.hasText(path) || !StringUtils.hasText(regex) || replacement == null) {
            return path;
        }
        return path.replaceFirst(regex, replacement);
    }

    public static void validateRegex(String regex) {
        if (!StringUtils.hasText(regex)) {
            return;
        }
        Pattern.compile(regex);
    }

    /**
     * Converts legacy prefix config (/a -> /b) to regex form when loading old data.
     */
    public static LegacyRewrite toLegacyRegexForm(String fromPrefix, String toPrefix) {
        if (!StringUtils.hasText(fromPrefix) || fromPrefix.startsWith("^")) {
            return null;
        }
        String normalized = normalizePrefix(fromPrefix);
        if (normalized == null) {
            return null;
        }
        String regex = "^" + Pattern.quote(normalized) + "(/.*)?$";
        String replacement = (toPrefix == null ? "" : normalizePrefixOrEmpty(toPrefix)) + "$1";
        return new LegacyRewrite(regex, replacement);
    }

    private static String normalizePrefix(String prefix) {
        String trimmed = prefix.trim();
        if (!trimmed.startsWith("/")) {
            trimmed = "/" + trimmed;
        }
        while (trimmed.length() > 1 && trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String normalizePrefixOrEmpty(String prefix) {
        if (!StringUtils.hasText(prefix)) {
            return "";
        }
        return normalizePrefix(prefix);
    }

    public record LegacyRewrite(String regex, String replacement) {
    }
}
