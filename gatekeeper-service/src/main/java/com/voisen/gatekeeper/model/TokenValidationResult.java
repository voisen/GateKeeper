package com.voisen.gatekeeper.model;

/**
 * 上游 Token 校验结果，含缓存 ttl（秒）。
 */
public record TokenValidationResult(boolean valid, long ttlSeconds, long expiresAtEpochMs) {

    public static TokenValidationResult invalid() {
        return new TokenValidationResult(false, 0, 0);
    }

    public static TokenValidationResult of(boolean valid, long ttlSeconds) {
        if (!valid || ttlSeconds <= 0) {
            return invalid();
        }
        long expiresAt = System.currentTimeMillis() + ttlSeconds * 1000L;
        return new TokenValidationResult(true, ttlSeconds, expiresAt);
    }

    public boolean cacheable() {
        return valid && ttlSeconds > 0 && expiresAtEpochMs > System.currentTimeMillis();
    }

    public boolean isExpired() {
        return expiresAtEpochMs <= System.currentTimeMillis();
    }

    public long remainingTtlSeconds() {
        long remainingMs = expiresAtEpochMs - System.currentTimeMillis();
        return Math.max(0, (remainingMs + 999) / 1000);
    }
}
