package com.voisen.gatekeeper.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 路由级响应 gzip 压缩的全局默认参数。
 */
@Data
@Component
@ConfigurationProperties(prefix = "gateway.response-compression")
public class GatewayResponseCompressionProperties {

    /** 低于该字节数的响应不压缩 */
    private int minBytes = 1024;

    /** 允许 gzip 的 Content-Type 前缀白名单 */
    private List<String> contentTypes = new ArrayList<>(List.of(
            "application/json",
            "application/xml",
            "text/xml",
            "text/html",
            "text/css",
            "application/javascript",
            "text/javascript"
    ));
}
