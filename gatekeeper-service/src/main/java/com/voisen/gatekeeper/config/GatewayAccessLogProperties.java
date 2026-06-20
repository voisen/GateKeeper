package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "gateway.logging.access")
public class GatewayAccessLogProperties {

    private boolean enabled = true;

    /** 单条请求/响应体最大记录长度（字符） */
    private int maxBodyLength = 8192;

    /** 上游响应读取超时 */
    private Duration responseTimeout = Duration.ofSeconds(30);
}
