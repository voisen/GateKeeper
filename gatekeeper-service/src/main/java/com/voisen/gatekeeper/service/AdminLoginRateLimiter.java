package com.voisen.gatekeeper.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.voisen.gatekeeper.config.AdminProperties;
import com.voisen.gatekeeper.exception.LoginRateLimitedException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;

/**
 * 按 IP 限制管理员登录失败次数与登录频率。
 */
@Component
public class AdminLoginRateLimiter {

    private record AttemptState(int failures, Instant lockedUntil) {
    }

    private static final long LOGIN_MIN_INTERVAL_SECONDS = 3;

    private final AdminProperties adminProperties;
    private final Cache<String, AttemptState> attempts;
    /** 记录每个 IP 上次登录尝试的时间戳，用于频率限制 */
    private final Cache<String, Instant> lastRequestTimestamps;

    public AdminLoginRateLimiter(AdminProperties adminProperties) {
        this.adminProperties = adminProperties;
        Duration lockDuration = adminProperties.getLoginLockDuration();
        this.attempts = Caffeine.newBuilder()
                .expireAfterWrite(lockDuration.multipliedBy(2))
                .maximumSize(100_000)
                .build();
        this.lastRequestTimestamps = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(LOGIN_MIN_INTERVAL_SECONDS * 2))
                .maximumSize(100_000)
                .build();
    }

    /**
     * 检查登录频率限制：同一 IP 两次登录请求间隔不得少于 3 秒。
     */
    public void checkRateLimit(String clientIp) {
        if (!StringUtils.hasText(clientIp)) {
            return;
        }
        Instant last = lastRequestTimestamps.getIfPresent(clientIp);
        if (last != null) {
            Instant now = Instant.now();
            long elapsed = Duration.between(last, now).getSeconds();
            if (elapsed < LOGIN_MIN_INTERVAL_SECONDS) {
                long retryAfter = LOGIN_MIN_INTERVAL_SECONDS - elapsed;
                throw new LoginRateLimitedException(
                        "登录操作过于频繁，请 " + retryAfter + " 秒后再试",
                        retryAfter);
            }
        }
    }

    /**
     * 记录本次登录请求的时间戳，用于频率计算。
     */
    public void recordAttempt(String clientIp) {
        if (StringUtils.hasText(clientIp)) {
            lastRequestTimestamps.put(clientIp, Instant.now());
        }
    }

    /**
     * 检查 IP 是否因失败次数过多而被锁定。
     */
    public void checkAllowed(String clientIp) {
        if (!StringUtils.hasText(clientIp)) {
            return;
        }
        AttemptState state = attempts.getIfPresent(clientIp);
        if (state == null || state.lockedUntil() == null) {
            return;
        }
        Instant now = Instant.now();
        if (now.isBefore(state.lockedUntil())) {
            long retryAfter = Math.max(1, Duration.between(now, state.lockedUntil()).getSeconds());
            throw new LoginRateLimitedException(
                    "登录失败次数过多，请 " + formatMinutes(retryAfter) + " 后再试",
                    retryAfter);
        }
        attempts.invalidate(clientIp);
    }

    public void onFailure(String clientIp) {
        if (!StringUtils.hasText(clientIp)) {
            return;
        }
        int maxFailures = Math.max(1, adminProperties.getLoginMaxFailures());
        Duration lockDuration = adminProperties.getLoginLockDuration();
        attempts.asMap().compute(clientIp, (ip, current) -> {
            int failures = current == null ? 1 : current.failures() + 1;
            if (failures >= maxFailures) {
                return new AttemptState(failures, Instant.now().plus(lockDuration));
            }
            return new AttemptState(failures, null);
        });
    }

    public void onSuccess(String clientIp) {
        if (StringUtils.hasText(clientIp)) {
            attempts.invalidate(clientIp);
        }
    }

    private static String formatMinutes(long retryAfterSeconds) {
        if (retryAfterSeconds >= 60) {
            long minutes = (retryAfterSeconds + 59) / 60;
            return minutes + " 分钟";
        }
        return retryAfterSeconds + " 秒";
    }
}
