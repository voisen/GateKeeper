package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "gateway.admin")
public class AdminProperties {

    private int tokenExpireHours = 24;

    /** 连续登录失败多少次后锁定 */
    private int loginMaxFailures = 6;

    /** 登录失败锁定时间 */
    private Duration loginLockDuration = Duration.ofMinutes(10);

    /** 过期管理员会话定时清理间隔 */
    private Duration sessionCleanupInterval = Duration.ofHours(1);

    /**
     * 允许跨域访问管理 API 的前端地址，逗号分隔；支持 * 或 http://host:* 通配。
     * 生产环境建议设置为实际部署域名（如 https://admin.example.com），
     * 避免使用 localhost 通配，以防止本地恶意应用跨域窃取会话。
     */
    private String corsAllowedOrigins = "";

    public List<String> corsOriginList() {
        return Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
