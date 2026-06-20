package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.constant.GatewayConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErrorCodeUtilsTest {

    @Test
    void defaultPagesUseAdminErrorPrefix() {
        assertEquals("/gatekeeper-admin/error/4xx", ErrorCodeUtils.DEFAULT_4XX_PAGE);
        assertEquals("/gatekeeper-admin/error/5xx", ErrorCodeUtils.DEFAULT_5XX_PAGE);
        assertEquals(GatewayConstants.ADMIN_PATH_PREFIX + "/error/", ErrorCodeUtils.ERROR_PAGE_PREFIX);
    }

    @Test
    void normalizeCategorySupportsAliases() {
        assertEquals("4xx", ErrorCodeUtils.normalizeCategory("4xx"));
        assertEquals("4xx", ErrorCodeUtils.normalizeCategory("40x"));
        assertEquals("5xx", ErrorCodeUtils.normalizeCategory("50x"));
        assertEquals("404", ErrorCodeUtils.normalizeCategory("404"));
    }

    @Test
    void resolveDisplayStatusCodeMapsCategoryAndNumericCodes() {
        assertEquals(404, ErrorCodeUtils.resolveDisplayStatusCode("4xx"));
        assertEquals(502, ErrorCodeUtils.resolveDisplayStatusCode("5xx"));
        assertEquals(403, ErrorCodeUtils.resolveDisplayStatusCode("403"));
        assertEquals(500, ErrorCodeUtils.resolveDisplayStatusCode("invalid"));
    }

    @Test
    void shouldRenderInternallyForBuiltInPages() {
        assertTrue(ErrorCodeUtils.shouldRenderInternally(null));
        assertTrue(ErrorCodeUtils.shouldRenderInternally(""));
        assertTrue(ErrorCodeUtils.shouldRenderInternally("   "));
        assertTrue(ErrorCodeUtils.shouldRenderInternally(ErrorCodeUtils.DEFAULT_4XX_PAGE));
        assertTrue(ErrorCodeUtils.shouldRenderInternally(ErrorCodeUtils.DEFAULT_5XX_PAGE));
        assertTrue(ErrorCodeUtils.shouldRenderInternally("/gatekeeper-admin/error/404"));
        assertTrue(ErrorCodeUtils.shouldRenderInternally("/gateway-error/4xx"));
        assertTrue(ErrorCodeUtils.shouldRenderInternally("/gateway-error/502"));
        assertTrue(ErrorCodeUtils.shouldRenderInternally("/error/4xx.html"));
    }

    @Test
    void shouldNotRenderInternallyForExternalPages() {
        assertFalse(ErrorCodeUtils.shouldRenderInternally("https://example.com/error"));
        assertFalse(ErrorCodeUtils.shouldRenderInternally("/custom/error-page"));
    }
}
