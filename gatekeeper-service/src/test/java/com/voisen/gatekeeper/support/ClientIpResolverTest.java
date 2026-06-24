package com.voisen.gatekeeper.support;

import com.voisen.gatekeeper.enums.ClientIpSourceMode;
import com.voisen.gatekeeper.model.ClientIpSourceConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientIpResolverTest {

    private final ClientIpResolver resolver = new ClientIpResolver();

    @BeforeEach
    void resetConfig() {
        resolver.updateConfig(ClientIpSourceConfig.remoteDefault());
    }

    @Test
    void remoteModeUsesSocketAddress() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/")
                .remoteAddress(new InetSocketAddress("203.0.113.8", 12345))
                .header("X-Forwarded-For", "192.168.1.10")
                .build();

        assertEquals("203.0.113.8", resolver.resolve(request));
    }

    @Test
    void headerModeUsesConfiguredHeadersInOrder() {
        resolver.updateConfig(ClientIpSourceConfig.builder()
                .mode(ClientIpSourceMode.HEADER)
                .headerNames(List.of("X-Real-IP", "X-Forwarded-For"))
                .build());

        MockServerHttpRequest request = MockServerHttpRequest.get("/")
                .header("X-Real-IP", "10.1.2.3")
                .header("X-Forwarded-For", "192.168.1.10")
                .remoteAddress(new InetSocketAddress("127.0.0.1", 80))
                .build();

        assertEquals("10.1.2.3", resolver.resolve(request));
    }

    @Test
    void headerModeFallsBackToRemoteWhenHeadersMissing() {
        resolver.updateConfig(ClientIpSourceConfig.builder()
                .mode(ClientIpSourceMode.HEADER)
                .headerNames(List.of("X-Forwarded-For"))
                .build());

        MockServerHttpRequest request = MockServerHttpRequest.get("/")
                .remoteAddress(new InetSocketAddress("198.51.100.4", 80))
                .build();

        assertEquals("198.51.100.4", resolver.resolve(request));
    }

    @Test
    void headerModeUsesFirstForwardedIp() {
        resolver.updateConfig(ClientIpSourceConfig.builder()
                .mode(ClientIpSourceMode.HEADER)
                .headerNames(List.of("X-Forwarded-For"))
                .build());

        MockServerHttpRequest request = MockServerHttpRequest.get("/")
                .header("X-Forwarded-For", "192.168.1.30, 10.0.0.1")
                .remoteAddress(new InetSocketAddress("10.0.0.1", 80))
                .build();

        assertEquals("192.168.1.30", resolver.resolve(request));
    }
}
