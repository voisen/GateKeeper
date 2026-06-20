package com.voisen.gatekeeper.service.auth;

import com.github.benmanes.caffeine.cache.Expiry;
import com.voisen.gatekeeper.config.GatewayAuthCacheProperties;
import com.voisen.gatekeeper.model.TokenValidationResult;

import java.util.concurrent.TimeUnit;

/**
 * 按上游返回的 expiresAt 为 Token 校验结果设置逐条过期时间。
 */
final class TokenValidationCacheExpiry implements Expiry<String, TokenValidationResult> {

    private final long maxTtlNanos;

    TokenValidationCacheExpiry(GatewayAuthCacheProperties properties) {
        this.maxTtlNanos = Math.max(1L, properties.getMaxTtl().toNanos());
    }

    @Override
    public long expireAfterCreate(String key, TokenValidationResult value, long currentTime) {
        return nanosUntilExpiry(value);
    }

    @Override
    public long expireAfterUpdate(String key, TokenValidationResult value, long currentTime, long currentDuration) {
        return nanosUntilExpiry(value);
    }

    @Override
    public long expireAfterRead(String key, TokenValidationResult value, long currentTime, long currentDuration) {
        return currentDuration;
    }

    private long nanosUntilExpiry(TokenValidationResult value) {
        if (value == null || !value.valid()) {
            return 0;
        }
        long remainingNanos = TimeUnit.MILLISECONDS.toNanos(
                Math.max(0, value.expiresAtEpochMs() - System.currentTimeMillis()));
        if (remainingNanos <= 0) {
            return 0;
        }
        return Math.min(remainingNanos, maxTtlNanos);
    }
}
