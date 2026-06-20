package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.config.GatewayAuthCacheProperties;
import com.voisen.gatekeeper.model.TokenValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpstreamAuthResponseParserTest {

    private GatewayAuthCacheProperties properties;

    @BeforeEach
    void setUp() {
        properties = new GatewayAuthCacheProperties();
        properties.setRequireTtl(true);
        properties.setMaxTtl(Duration.ofHours(24));
    }

    @Test
    void parsesValidWithTtl() {
        TokenValidationResult result = UpstreamAuthResponseParser.parse(Map.of("valid", true, "ttl", 300), properties);
        assertTrue(result.valid());
        assertTrue(result.ttlSeconds() <= 300);
    }

    @Test
    void parsesSuccessAndTtlSeconds() {
        TokenValidationResult result = UpstreamAuthResponseParser.parse(
                Map.of("success", true, "ttlSeconds", 120), properties);
        assertTrue(result.valid());
    }

    @Test
    void parsesCodeZeroAsValid() {
        TokenValidationResult result = UpstreamAuthResponseParser.parse(Map.of("code", 0, "ttl", 60), properties);
        assertTrue(result.valid());
    }

    @Test
    void rejectsMissingTtlWhenRequired() {
        TokenValidationResult result = UpstreamAuthResponseParser.parse(Map.of("valid", true), properties);
        assertFalse(result.valid());
    }

    @Test
    void capsTtlToMax() {
        properties.setMaxTtl(Duration.ofSeconds(100));
        TokenValidationResult result = UpstreamAuthResponseParser.parse(Map.of("valid", true, "ttl", 500), properties);
        assertTrue(result.valid());
        assertTrue(result.ttlSeconds() <= 100);
    }

    @Test
    void rejectsInvalidBody() {
        assertFalse(UpstreamAuthResponseParser.parse(null, properties).valid());
        assertFalse(UpstreamAuthResponseParser.parse(Map.of("valid", false, "ttl", 60), properties).valid());
    }
}
