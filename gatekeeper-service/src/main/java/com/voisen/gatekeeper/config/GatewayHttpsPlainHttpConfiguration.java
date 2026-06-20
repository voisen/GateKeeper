package com.voisen.gatekeeper.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.reactor.netty.NettyServerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import reactor.netty.tcp.SslProvider;

/**
 * HTTPS 端口收到明文 HTTP 时，在 TLS 握手前 308 跳转到 HTTPS（Reactor Netty 内置，类似 nginx 497）。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "server.ssl.enabled", havingValue = "true")
public class GatewayHttpsPlainHttpConfiguration {

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    public NettyServerCustomizer plainHttpOnHttpsRedirectCustomizer() {
        return httpServer -> {
            SslProvider sslProvider = httpServer.configuration().sslProvider();
            if (sslProvider == null || httpServer.configuration().redirectHttpToHttps()) {
                return httpServer;
            }
            return httpServer.secure(sslProvider, true);
        };
    }
}
