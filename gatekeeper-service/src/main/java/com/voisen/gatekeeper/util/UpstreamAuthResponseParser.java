package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.config.GatewayAuthCacheProperties;
import com.voisen.gatekeeper.model.TokenValidationResult;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Map;

public final class UpstreamAuthResponseParser {

    private UpstreamAuthResponseParser() {
    }

    @SuppressWarnings("unchecked")
    public static TokenValidationResult parse(Map<String, Object> body, GatewayAuthCacheProperties properties) {
        if (body == null || body.isEmpty()) {
            return TokenValidationResult.invalid();
        }
        boolean valid = resolveValid(body);
        if (!valid) {
            return TokenValidationResult.invalid();
        }
        Long ttlSeconds = resolveTtlSeconds(body);
        if (ttlSeconds == null || ttlSeconds <= 0) {
            if (properties.isRequireTtl()) {
                return TokenValidationResult.invalid();
            }
            return TokenValidationResult.invalid();
        }
        long cappedTtl = capTtl(ttlSeconds, properties.getMaxTtl());
        return TokenValidationResult.of(true, cappedTtl);
    }

    private static boolean resolveValid(Map<String, Object> body) {
        Object valid = body.get("valid");
        if (valid instanceof Boolean bool) {
            return bool;
        }
        Object success = body.get("success");
        if (success instanceof Boolean bool) {
            return bool;
        }
        Object code = body.get("code");
        if (code instanceof Number number) {
            return number.intValue() == 0;
        }
        return false;
    }

    private static Long resolveTtlSeconds(Map<String, Object> body) {
        Object ttl = body.get("ttl");
        if (ttl == null) {
            ttl = body.get("ttlSeconds");
        }
        if (ttl instanceof Number number) {
            return number.longValue();
        }
        if (ttl instanceof String text && StringUtils.hasText(text)) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static long capTtl(long ttlSeconds, Duration maxTtl) {
        long maxSeconds = Math.max(1, maxTtl.getSeconds());
        return Math.min(ttlSeconds, maxSeconds);
    }
}
