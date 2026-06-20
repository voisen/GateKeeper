package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Locale;

/**
 * 将上游 3xx 响应中的 Location 改写为客户端可见的网关地址，并保留路由前缀根路径（如 /cloud/）。
 */
public final class RedirectLocationRewriteUtils {

    private RedirectLocationRewriteUtils() {
    }

    public static void rewriteIfNeeded(ServerWebExchange exchange, RouteRuntimeConfig config) {
        if (config == null) {
            return;
        }
        HttpHeaders headers = exchange.getResponse().getHeaders();
        String location = headers.getFirst(HttpHeaders.LOCATION);
        if (!StringUtils.hasText(location)) {
            return;
        }

        URI gatewayRequestUrl = exchange.getAttribute(
                ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
        if (gatewayRequestUrl == null) {
            return;
        }

        URI resolvedLocation = resolveLocationUri(location.trim(), gatewayRequestUrl);
        if (!shouldRewrite(resolvedLocation, gatewayRequestUrl, config)) {
            return;
        }

        String rewritten = buildClientLocation(exchange, resolvedLocation, gatewayRequestUrl, config);
        if (StringUtils.hasText(rewritten)) {
            headers.setLocation(URI.create(rewritten));
        }
    }

    static URI resolveLocationUri(String location, URI gatewayRequestUrl) {
        URI locationUri = URI.create(location);
        if (locationUri.isAbsolute()) {
            return locationUri;
        }
        if (location.startsWith("/")) {
            return URI.create(gatewayRequestUrl.getScheme() + "://"
                    + gatewayRequestUrl.getAuthority()
                    + normalizePath(location));
        }
        String basePath = normalizePath(gatewayRequestUrl.getRawPath());
        if (!basePath.endsWith("/")) {
            int slash = basePath.lastIndexOf('/');
            basePath = slash <= 0 ? "/" : basePath.substring(0, slash + 1);
        }
        String resolvedPath = joinPaths(basePath, location);
        return URI.create(gatewayRequestUrl.getScheme() + "://"
                + gatewayRequestUrl.getAuthority()
                + resolvedPath);
    }

    static boolean shouldRewrite(URI resolvedLocation, URI gatewayRequestUrl, RouteRuntimeConfig config) {
        if (!resolvedLocation.isAbsolute()) {
            return true;
        }
        String locationAuthority = authorityKey(resolvedLocation);
        if (authorityKey(gatewayRequestUrl).equals(locationAuthority)) {
            return true;
        }
        if (config.getBackends() == null) {
            return false;
        }
        for (RouteRuntimeConfig.BackendNode backend : config.getBackends()) {
            if (!backend.isEnabled() || !StringUtils.hasText(backend.getUri())) {
                continue;
            }
            if (authorityMatches(backend.getUri(), locationAuthority)) {
                return true;
            }
        }
        return false;
    }

    static String buildClientLocation(ServerWebExchange exchange,
                                      URI resolvedLocation,
                                      URI gatewayRequestUrl,
                                      RouteRuntimeConfig config) {
        ServerHttpRequest request = exchange.getRequest();
        String scheme = request.getURI().getScheme();
        String hostHeader = request.getHeaders().getFirst(HttpHeaders.HOST);
        if (!StringUtils.hasText(hostHeader)) {
            hostHeader = request.getURI().getAuthority();
        }
        if (!StringUtils.hasText(scheme) || !StringUtils.hasText(hostHeader)) {
            return null;
        }

        String clientPath = normalizePath(request.getURI().getRawPath());
        String backendRequestPath = normalizePath(gatewayRequestUrl.getRawPath());
        String locationPath = normalizePath(resolvedLocation.getRawPath());
        String gatewayPath = mapBackendPathToGatewayPath(
                clientPath, backendRequestPath, locationPath, config);

        UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                .scheme(scheme)
                .uri(URI.create(scheme + "://" + hostHeader.trim()))
                .replacePath(gatewayPath);
        if (StringUtils.hasText(resolvedLocation.getRawQuery())) {
            builder.query(resolvedLocation.getRawQuery());
        }
        if (StringUtils.hasText(resolvedLocation.getRawFragment())) {
            builder.fragment(resolvedLocation.getRawFragment());
        }
        return builder.build(true).toUriString();
    }

    /**
     * 将上游 Location 路径映射为网关对外路径。
     * <p>
     * 优先级：
     * 1. 修正因相对路径解析错误产生的多余路由后缀
     * 2. 已是网关路由前缀下的路径（上游回显 context path，避免 /git + /git/... 重复）
     * 3. 当前上游请求的延续（同资源 trailing slash 等）
     * 4. 落在上游 base URI path 下的跨路径重定向
     * 5. 上游根路径下的绝对路径（如 /user/login）→ 拼到路由前缀后
     */
    static String mapBackendPathToGatewayPath(String clientPath,
                                              String backendRequestPath,
                                              String locationPath,
                                              RouteRuntimeConfig config) {
        String routePrefix = extractRoutePrefix(config.getPathPattern());
        String backendBasePath = extractBackendBasePath(config);
        locationPath = stripSpuriousRouteSuffix(locationPath, clientPath, routePrefix);

        if (isPathUnderPrefix(locationPath, routePrefix)) {
            return ensureRouteRootStyle(locationPath, config.getPathPattern());
        }

        String requestSuffix = extractRequestSuffix(backendRequestPath, locationPath);
        if (requestSuffix != null) {
            if (requestSuffix.isEmpty()) {
                return ensureRouteRootStyle(clientPath, config.getPathPattern());
            }
            return ensureRouteRootStyle(joinPaths(clientPath, requestSuffix), config.getPathPattern());
        }

        if (!"/".equals(backendBasePath) && isPathUnderPrefix(locationPath, backendBasePath)) {
            String rest = locationPath.substring(backendBasePath.length());
            if (rest.isEmpty()) {
                return ensureRouteRootStyle(routePrefix, config.getPathPattern());
            }
            return ensureRouteRootStyle(joinPaths(routePrefix, rest), config.getPathPattern());
        }

        return ensureRouteRootStyle(joinPaths(routePrefix, locationPath), config.getPathPattern());
    }

    /**
     * 判断 Location 是否为当前上游请求的延续；返回 null 表示跨路径重定向（如登录页）。
     */
    static String extractRequestSuffix(String backendRequestPath, String locationPath) {
        if (locationPath.equals(backendRequestPath)) {
            return "";
        }
        if ("/".equals(backendRequestPath)) {
            return locationPath.equals("/") ? "" : null;
        }
        if (locationPath.startsWith(backendRequestPath)) {
            String rest = locationPath.substring(backendRequestPath.length());
            if (rest.isEmpty() || rest.startsWith("/")) {
                return rest.isEmpty() ? "/" : rest;
            }
        }
        return null;
    }

    static String stripSpuriousRouteSuffix(String locationPath, String clientPath, String routePrefix) {
        String marker = lastPathSegment(routePrefix);
        if (!StringUtils.hasText(marker)) {
            marker = lastPathSegment(clientPath);
        }
        if (!StringUtils.hasText(marker)) {
            return locationPath;
        }
        String suffix = "/" + marker;
        if (locationPath.endsWith(suffix) && locationPath.length() > suffix.length()) {
            return normalizePath(locationPath.substring(0, locationPath.length() - suffix.length()));
        }
        return locationPath;
    }

    static String extractBackendBasePath(RouteRuntimeConfig config) {
        if (config.getBackends() == null) {
            return "/";
        }
        for (RouteRuntimeConfig.BackendNode backend : config.getBackends()) {
            if (!backend.isEnabled() || !StringUtils.hasText(backend.getUri())) {
                continue;
            }
            String path = URI.create(backend.getUri().trim()).getRawPath();
            return StringUtils.hasText(path) ? normalizePath(path) : "/";
        }
        return "/";
    }

    static boolean isPathUnderPrefix(String path, String prefix) {
        if (!StringUtils.hasText(prefix) || "/".equals(prefix)) {
            return false;
        }
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    static String lastPathSegment(String path) {
        if (!StringUtils.hasText(path) || "/".equals(path)) {
            return null;
        }
        String normalized = normalizePath(path);
        int slash = normalized.lastIndexOf('/');
        if (slash < 0 || slash == normalized.length() - 1) {
            return null;
        }
        return normalized.substring(slash + 1);
    }

    static String joinPaths(String base, String suffix) {
        if (!StringUtils.hasText(suffix)) {
            return base;
        }
        if ("/".equals(suffix)) {
            return base.endsWith("/") ? base : base + "/";
        }
        if (base.endsWith("/") && suffix.startsWith("/")) {
            return base + suffix.substring(1);
        }
        if (!base.endsWith("/") && !suffix.startsWith("/")) {
            return base + "/" + suffix;
        }
        return base + suffix;
    }

    static String ensureRouteRootStyle(String path, String pathPattern) {
        String routePrefix = extractRoutePrefix(pathPattern);
        if (!StringUtils.hasText(routePrefix)) {
            return path;
        }
        if (path.equals(routePrefix)) {
            return routePrefix + "/";
        }
        return path;
    }

    static String extractRoutePrefix(String pathPattern) {
        if (!StringUtils.hasText(pathPattern)) {
            return "";
        }
        String pattern = pathPattern.trim();
        if (pattern.endsWith("/**")) {
            return normalizePath(pattern.substring(0, pattern.length() - 3));
        }
        if (pattern.endsWith("/*")) {
            return normalizePath(pattern.substring(0, pattern.length() - 2));
        }
        return normalizePath(pattern);
    }

    static String normalizePath(String path) {
        if (!StringUtils.hasText(path)) {
            return "/";
        }
        return path.startsWith("/") ? path : "/" + path;
    }

    static boolean authorityMatches(String backendUri, String locationAuthority) {
        if (!StringUtils.hasText(backendUri)) {
            return false;
        }
        return authorityKey(URI.create(backendUri.trim())).equals(locationAuthority);
    }

    static String authorityKey(URI uri) {
        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            return "";
        }
        int port = uri.getPort();
        if (port < 0) {
            String scheme = uri.getScheme();
            if ("https".equalsIgnoreCase(scheme)) {
                port = 443;
            } else if ("http".equalsIgnoreCase(scheme)) {
                port = 80;
            }
        }
        return host.toLowerCase(Locale.ROOT) + ":" + port;
    }
}
