package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Data
@ConfigurationProperties(prefix = "gateway.auth.cache")
public class GatewayAuthCacheProperties {

    /** 本地缓存最大条目数 */
    private long localMaxSize = 10_000;

    /** 上游未返回 ttl 时是否拒绝缓存（仍返回校验结果） */
    private boolean requireTtl = true;

    /** 允许缓存的最大 ttl，防止上游返回过大值 */
    private Duration maxTtl = Duration.ofHours(24);

    /** 是否启用 Redis 二级缓存（需同时配置 spring.data.redis） */
    private boolean redisEnabled = false;

    /** 校验请求超时 */
    private Duration upstreamTimeout = Duration.ofSeconds(5);
}
