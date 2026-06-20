package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.service.IGatewayHttpClientHolder;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import org.springframework.stereotype.Component;
import reactor.netty.http.client.HttpClient;

/**
 * 网关 HTTP 客户端持有者实现，预构建安全与忽略 SSL 两种 Reactor Netty 客户端。
 */
@Component("gatewayHttpClientHolder")
public class GatewayHttpClientHolderImpl implements IGatewayHttpClientHolder {

    private final HttpClient secureClient = HttpClient.create();
    private final HttpClient insecureClient = buildInsecureClient();

    @Override
    public HttpClient getSecureClient() {
        return secureClient;
    }

    @Override
    public HttpClient getInsecureClient() {
        return insecureClient;
    }

    private HttpClient buildInsecureClient() {
        try {
            SslContext sslContext = SslContextBuilder.forClient()
                    .trustManager(InsecureTrustManagerFactory.INSTANCE)
                    .build();
            return HttpClient.create().secure(spec -> spec.sslContext(sslContext));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to build upstream insecure HttpClient", ex);
        }
    }
}
