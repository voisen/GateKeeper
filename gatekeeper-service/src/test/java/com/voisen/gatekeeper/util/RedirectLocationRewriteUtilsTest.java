package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR;

class RedirectLocationRewriteUtilsTest {

    @Test
    void loginRedirectMapsToRoutePrefixNotAppendedToLoginPath() {
        RouteRuntimeConfig config = routeConfig("/test-service/**", "http://localhost:8888/");
        ServerWebExchange exchange = exchange(
                "http://gateway/test-service",
                "http://localhost:8888/test-service",
                "/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/test-service/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void gitRouteDoesNotDoublePrefixWhenBackendEchoesContextPath() {
        RouteRuntimeConfig config = routeConfig("/git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/git",
                "http://localhost:8888/",
                "/git/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/git/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void gitRouteMapsRootRelativeLoginPath() {
        RouteRuntimeConfig config = routeConfig("/git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/git",
                "http://localhost:8888/",
                "/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/git/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void myGitRouteRedirectsToMyGitUserLoginWhenBackendEchoesContextPath() {
        RouteRuntimeConfig config = routeConfig("/my-git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/my-git",
                "http://localhost:8888/",
                "/my-git/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/my-git/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void myGitRouteRedirectsToMyGitUserLoginWhenBackendReturnsRootRelativePath() {
        RouteRuntimeConfig config = routeConfig("/my-git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/my-git",
                "http://localhost:8888/",
                "/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/my-git/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void gitRouteExactPathPatternAlsoWorks() {
        RouteRuntimeConfig config = routeConfig("/git", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/git",
                "http://localhost:8888/",
                "/git/user/login");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/git/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void gitlabPathDoesNotMatchGitRoutePrefix() {
        RouteRuntimeConfig config = routeConfig("/git/**", "http://localhost:8888/", 1);
        String gatewayPath = RedirectLocationRewriteUtils.mapBackendPathToGatewayPath(
                "/git",
                "/",
                "/gitlab/admin",
                config);

        assertEquals("/git/gitlab/admin", gatewayPath);
    }

    @Test
    void stripsSpuriousServiceSuffixFromBadRelativeLoginRedirect() {
        RouteRuntimeConfig config = routeConfig("/test-service/**", "http://localhost:8888/");
        ServerWebExchange exchange = exchange(
                "http://gateway/test-service",
                "http://localhost:8888/test-service",
                "/user/login/test-service");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/test-service/user/login",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void sameBackendPathTrailingSlashRedirectUsesClientPath() {
        RouteRuntimeConfig config = RouteRuntimeConfig.builder()
                .routeId("test")
                .pathPattern("/route/**")
                .stripPrefix(1)
                .backends(List.of(
                        RouteRuntimeConfig.BackendNode.builder()
                                .id(1L)
                                .uri("http://localhost:8888/test")
                                .enabled(true)
                                .build()))
                .build();
        ServerWebExchange exchange = exchange(
                "http://gateway/route",
                "http://localhost:8888/test",
                "/test");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/route/",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void backendRootRedirectRewritesToGatewayRouteRoot() {
        RouteRuntimeConfig config = routeConfig("/route/**", "http://localhost:8888/test");
        ServerWebExchange exchange = exchange(
                "http://gateway/route",
                "http://localhost:8888/test",
                "/test/");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/route/",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void backendBasePathMapsCrossPathRedirect() {
        RouteRuntimeConfig config = routeConfig("/cloud/**", "http://localhost:8888/cloud", 1);
        String gatewayPath = RedirectLocationRewriteUtils.mapBackendPathToGatewayPath(
                "/cloud",
                "/",
                "/cloud/user/login",
                config);

        assertEquals("/cloud/user/login", gatewayPath);
    }

    @Test
    void extractRequestSuffixDoesNotTreatRootRequestAsPrefixOfEveryPath() {
        assertNull(RedirectLocationRewriteUtils.extractRequestSuffix("/", "/user/login"));
        assertEquals("", RedirectLocationRewriteUtils.extractRequestSuffix("/", "/"));
    }

    @Test
    void extractRequestSuffixHandlesSameResourceTrailingSlash() {
        assertEquals("/", RedirectLocationRewriteUtils.extractRequestSuffix("/test", "/test/"));
        assertEquals("/foo", RedirectLocationRewriteUtils.extractRequestSuffix("/test", "/test/foo"));
    }

    @Test
    void resolveRelativeLocationAgainstBackendRequestDirectory() {
        URI resolved = RedirectLocationRewriteUtils.resolveLocationUri(
                "login",
                URI.create("http://localhost:8888/test-service/"));

        assertEquals("/test-service/login", resolved.getRawPath());
    }

    @Test
    void relativeUserIndexHtmlFromGitRouteRoot() {
        RouteRuntimeConfig config = routeConfig("/git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/git",
                "http://localhost:8888/",
                "user/index.html");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/git/user/index.html",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void relativeUserIndexHtmlFromGitSubPath() {
        RouteRuntimeConfig config = routeConfig("/git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/git/docs",
                "http://localhost:8888/docs/",
                "user/index.html");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/git/docs/user/index.html",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void relativeUserIndexHtmlFromMyGitRouteRoot() {
        RouteRuntimeConfig config = routeConfig("/my-git/**", "http://localhost:8888/", 1);
        ServerWebExchange exchange = exchange(
                "http://gateway/my-git",
                "http://localhost:8888/",
                "user/index.html");

        RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, config);

        assertEquals("http://gateway/my-git/user/index.html",
                exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION));
    }

    @Test
    void resolveRelativeUserIndexHtmlAgainstBackendDirectory() {
        URI resolved = RedirectLocationRewriteUtils.resolveLocationUri(
                "user/index.html",
                URI.create("http://localhost:8888/docs/"));

        assertEquals("/docs/user/index.html", resolved.getRawPath());
    }

    @Test
    void resolveRelativeUserIndexHtmlAgainstBackendPathWithoutTrailingSlash() {
        URI resolved = RedirectLocationRewriteUtils.resolveLocationUri(
                "user/index.html",
                URI.create("http://localhost:8888/docs"));

        assertEquals("/user/index.html", resolved.getRawPath());
    }

    @Test
    void shouldRewriteWhenLocationMatchesBackendAuthority() {
        RouteRuntimeConfig config = routeConfig("/route/**", "http://localhost:8888/test");
        URI location = URI.create("http://localhost:8888/test/");
        URI gatewayRequest = URI.create("http://localhost:8888/test");

        assertTrue(RedirectLocationRewriteUtils.shouldRewrite(location, gatewayRequest, config));
    }

    @Test
    void shouldNotRewriteExternalLocation() {
        RouteRuntimeConfig config = routeConfig("/route/**", "http://localhost:8888/test");
        URI location = URI.create("https://sso.example.com/login");
        URI gatewayRequest = URI.create("http://localhost:8888/test");

        assertFalse(RedirectLocationRewriteUtils.shouldRewrite(location, gatewayRequest, config));
    }

    private static RouteRuntimeConfig routeConfig(String pathPattern, String backendUri) {
        return routeConfig(pathPattern, backendUri, 0);
    }

    private static RouteRuntimeConfig routeConfig(String pathPattern, String backendUri, int stripPrefix) {
        return RouteRuntimeConfig.builder()
                .routeId("test")
                .pathPattern(pathPattern)
                .stripPrefix(stripPrefix)
                .backends(List.of(
                        RouteRuntimeConfig.BackendNode.builder()
                                .id(1L)
                                .uri(backendUri)
                                .enabled(true)
                                .build()))
                .build();
    }

    private static ServerWebExchange exchange(String clientUrl, String gatewayRequestUrl, String location) {
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(clientUrl).build());
        exchange.getAttributes().put(GATEWAY_REQUEST_URL_ATTR, URI.create(gatewayRequestUrl));
        exchange.getResponse().getHeaders().setLocation(URI.create(location));
        return exchange;
    }
}
