package com.voisen.gatekeeper.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessLogContentTypeUtilsTest {

    @Test
    void skipsCompressedResponseBody() {
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("gzip"));
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("GZIP"));
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("deflate"));
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("br"));
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("x-gzip"));
        assertTrue(AccessLogContentTypeUtils.isCompressedContentEncoding("gzip, identity"));
    }

    @Test
    void allowsUncompressedResponseBody() {
        assertFalse(AccessLogContentTypeUtils.isCompressedContentEncoding(null));
        assertFalse(AccessLogContentTypeUtils.isCompressedContentEncoding(""));
        assertFalse(AccessLogContentTypeUtils.isCompressedContentEncoding("identity"));
    }

    @Test
    void shouldNotLogCompressedJsonResponse() {
        assertFalse(AccessLogContentTypeUtils.shouldLogResponseBody(
                "application/json", null, "gzip"));
        assertTrue(AccessLogContentTypeUtils.shouldLogResponseBody(
                "application/json", null, null));
    }
}
