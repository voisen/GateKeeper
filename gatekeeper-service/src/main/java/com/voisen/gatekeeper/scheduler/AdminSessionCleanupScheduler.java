package com.voisen.gatekeeper.scheduler;

import com.voisen.gatekeeper.config.AdminProperties;
import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.service.IAdminAuthService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 定时清理已过期的管理员会话。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSessionCleanupScheduler {

    private final IAdminAuthService adminAuthService;
    private final AdminProperties adminProperties;

    private ScheduledExecutorService scheduler;

    @PostConstruct
    void start() {
        long intervalMs = Math.max(60_000L, adminProperties.getSessionCleanupInterval().toMillis());
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, GatewayConstants.ADMIN_PATH_PREFIX + "-session-cleanup");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(this::cleanupSafely, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        log.info("Admin session cleanup scheduler started, interval={}ms", intervalMs);
    }

    @PreDestroy
    void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    private void cleanupSafely() {
        try {
            int removed = adminAuthService.cleanupExpiredSessions();
            if (removed > 0) {
                log.info("Cleaned up {} expired admin sessions", removed);
            }
        } catch (Exception ex) {
            log.warn("Failed to cleanup expired admin sessions: {}", ex.getMessage());
        }
    }
}
