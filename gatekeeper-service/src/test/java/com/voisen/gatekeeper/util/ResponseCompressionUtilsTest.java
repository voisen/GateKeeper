package com.voisen.gatekeeper.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseCompressionUtilsTest {

    private static final List<String> DEFAULT_TYPES = List.of(
            "application/json",
            "text/html"
    );

    @Test
    void acceptsGzipEncoding() {
        assertTrue(ResponseCompressionUtils.acceptsGzip("gzip"));
        assertTrue(ResponseCompressionUtils.acceptsGzip("gzip, deflate, br"));
        assertFalse(ResponseCompressionUtils.acceptsGzip("deflate, br"));
        assertFalse(ResponseCompressionUtils.acceptsGzip(null));
    }

    @Test
    void allowedCompressContentTypes() {
        assertTrue(ResponseCompressionUtils.isAllowedCompressContentType(
                "application/json;charset=UTF-8", DEFAULT_TYPES));
        assertTrue(ResponseCompressionUtils.isAllowedCompressContentType(
                "text/html", List.of("text/html")));
        assertFalse(ResponseCompressionUtils.isAllowedCompressContentType(
                "text/csv", DEFAULT_TYPES));
        assertFalse(ResponseCompressionUtils.isAllowedCompressContentType(
                "application/json", List.of()));
        assertFalse(ResponseCompressionUtils.isAllowedCompressContentType(
                "application/json", null));
    }

    @Test
    void shouldNotCompressDownloadsOrNonWhitelistedTypes() {
        assertFalse(ResponseCompressionUtils.shouldCompressResponse(
                "text/csv", "attachment; filename=\"data.csv\"", DEFAULT_TYPES));
        assertFalse(ResponseCompressionUtils.shouldCompressResponse(
                "application/json", "attachment; filename=\"export.json\"", DEFAULT_TYPES));
        assertTrue(ResponseCompressionUtils.shouldCompressResponse(
                "application/json", null, DEFAULT_TYPES));
    }

    @Test
    void detectsRangeRequest() {
        assertTrue(ResponseCompressionUtils.hasRangeRequest("bytes=0-1023"));
        assertFalse(ResponseCompressionUtils.hasRangeRequest(null));
    }
}
