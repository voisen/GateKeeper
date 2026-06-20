package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "gateway.logging.live")
public class GatewayLiveLogProperties {

    /** SSE 订阅者环形缓冲的最大事件数 */
    private int bufferSize = 5000;
}
