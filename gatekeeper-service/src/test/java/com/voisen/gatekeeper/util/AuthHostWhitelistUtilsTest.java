package com.voisen.gatekeeper.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import com.voisen.gatekeeper.model.ClientIpSourceConfig;
import com.voisen.gatekeeper.support.ClientIpResolver;

import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthHostWhitelistUtilsTest {

    @Test
    void emptyWhitelistNeverBypasses() {
        assertFalse(AuthHostWhitelistUtils.shouldBypassAuth(List.of(), "localhost"));
        assertFalse(AuthHostWhitelistUtils.shouldBypassAuth(null, "localhost"));
    }

    @Test
    void matchesExactHost() {
        List<String> whitelist = List.of("localhost", "api.example.com");
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "localhost"));
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "localhost:8080"));
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "api.example.com"));
        assertFalse(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "other.example.com"));
    }

    @Test
    void matchesDomainWildcard() {
        List<String> whitelist = List.of("*.yuming.com");
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "api.yuming.com"));
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "a.b.yuming.com"));
        assertFalse(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "yuming.com.org"));
    }

    @Test
    void matchesIpWildcard() {
        List<String> whitelist = List.of("192.168.1.*");
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "192.168.1.10"));
        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "192.168.1.10:8080"));
        assertFalse(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, "192.168.2.10"));
    }

    @Test
    void matchesClientIpWhenHostDoesNotMatch() {
        List<String> whitelist = List.of("192.168.1.*");
        ClientIpResolver resolver = new ClientIpResolver();
        resolver.updateConfig(ClientIpSourceConfig.remoteDefault());
        new com.voisen.gatekeeper.util.ClientIpUtilsBridge(resolver);

        MockServerHttpRequest request = MockServerHttpRequest.get("http://gateway.example.com/api")
                .header("Host", "gateway.example.com")
                .remoteAddress(new InetSocketAddress("192.168.1.20", 54321))
                .build();

        assertTrue(AuthHostWhitelistUtils.shouldBypassAuth(whitelist, request));
    }
}
