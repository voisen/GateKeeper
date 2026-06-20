package com.voisen.gatekeeper.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteAuthPathUtilsTest {

    @Test
    void autoExcludesRelativeLoginPathExactly() {
        assertTrue(RouteAuthPathUtils.isAutoExcludedLoginPath("/login", "/login"));
        assertTrue(RouteAuthPathUtils.isAutoExcludedLoginPath("/login/", "/login"));
        assertTrue(RouteAuthPathUtils.isAutoExcludedLoginPath("/login", "login?next=/home"));
    }

    @Test
    void doesNotAutoExcludeLoginSubPaths() {
        assertFalse(RouteAuthPathUtils.isAutoExcludedLoginPath("/login/admin", "/login"));
        assertFalse(RouteAuthPathUtils.isAutoExcludedLoginPath("/loginPage", "/login"));
        assertFalse(RouteAuthPathUtils.isAutoExcludedLoginPath("/api/login", "/login"));
    }

    @Test
    void doesNotAutoExcludeAbsoluteLoginUrl() {
        assertFalse(RouteAuthPathUtils.isAutoExcludedLoginPath("/login", "https://sso.example.com/login"));
        assertFalse(RouteAuthPathUtils.isAutoExcludedLoginPath("/login", "http://sso.example.com/login"));
    }

    @Test
    void excludePatternWithoutWildcardUsesExactMatch() {
        assertTrue(RouteAuthPathUtils.matchesExcludePattern("/login", "/login"));
        assertFalse(RouteAuthPathUtils.matchesExcludePattern("/login/admin", "/login"));
        assertFalse(RouteAuthPathUtils.matchesExcludePattern("/loginPage", "/login"));
    }

    @Test
    void excludePatternWithWildcardMatchesSubPaths() {
        assertTrue(RouteAuthPathUtils.matchesExcludePattern("/public/page", "/public/**"));
        assertTrue(RouteAuthPathUtils.matchesExcludePattern("/public", "/public/**"));
    }

    @Test
    void isAuthExcludedCombinesManualAndAutoLoginPath() {
        assertTrue(RouteAuthPathUtils.isAuthExcluded("/login", List.of(), "/login"));
        assertTrue(RouteAuthPathUtils.isAuthExcluded("/health", List.of("/health"), "/login"));
        assertFalse(RouteAuthPathUtils.isAuthExcluded("/secure", List.of(), "/login"));
    }
}
