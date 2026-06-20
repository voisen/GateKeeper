package com.voisen.gatekeeper.util;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * 审计日志中对敏感字段做掩码。
 */
public final class SensitiveFieldMasker {

    private static final Pattern JSON_SENSITIVE = Pattern.compile(
            "(\"(?:password|passwordHash|passwordSalt|token|oldPassword|newPassword|confirmPassword|tokenRevokeAuthToken)\"\\s*:\\s*)\"[^\"]*\"",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern QUERY_SENSITIVE = Pattern.compile(
            "(password|token|secret)=[^&\\s]*",
            Pattern.CASE_INSENSITIVE);

    private SensitiveFieldMasker() {
    }

    public static String mask(String raw) {
        if (!StringUtils.hasText(raw)) {
            return raw;
        }
        String masked = JSON_SENSITIVE.matcher(raw).replaceAll("$1\"***\"");
        return QUERY_SENSITIVE.matcher(masked).replaceAll("$1=***");
    }
}
