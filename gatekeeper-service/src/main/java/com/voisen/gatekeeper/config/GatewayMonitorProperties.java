package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Data
@ConfigurationProperties(prefix = "gateway.monitor")
public class GatewayMonitorProperties {

    /** 指标历史保留时间窗口，默认 5 分钟 */
    private Duration historyWindow = Duration.ofMinutes(15);

    /** 监控采样间隔，默认 2 秒 */
    private Duration sampleInterval = Duration.ofSeconds(2);
}
