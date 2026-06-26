package com.voisen.gatekeeper.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.entity.GatewayErrorConfig;
import com.voisen.gatekeeper.entity.GatewayRoute;
import com.voisen.gatekeeper.entity.GatewayRouteBackend;
import com.voisen.gatekeeper.enums.AuthType;
import com.voisen.gatekeeper.enums.LoadBalanceMode;
import com.voisen.gatekeeper.enums.PathMatchType;
import com.voisen.gatekeeper.enums.ProtocolType;
import com.voisen.gatekeeper.mapper.GatewayErrorConfigMapper;
import com.voisen.gatekeeper.mapper.GatewayRouteBackendMapper;
import com.voisen.gatekeeper.mapper.GatewayRouteMapper;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.service.ILoadBalancerSelector;
import com.voisen.gatekeeper.util.ErrorCodeUtils;
import com.voisen.gatekeeper.util.PathRewriteUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 路由运行时配置缓存实现，启动时及配置变更后从数据库加载到内存。
 */
@Slf4j
@Service("routeConfigCache")
@RequiredArgsConstructor
public class RouteConfigCacheImpl implements IRouteConfigCache {

    private final GatewayRouteMapper routeMapper;
    private final GatewayRouteBackendMapper backendMapper;
    private final GatewayErrorConfigMapper errorConfigMapper;
    private final ILoadBalancerSelector loadBalancerSelector;

    private final Map<String, RouteRuntimeConfig> routeByKey = new ConcurrentHashMap<>();
    private final Map<String, String> globalErrorPages = new ConcurrentHashMap<>();

    @PostConstruct
    void init() {
        refresh();
    }

    @Override
    public void refresh() {
        routeByKey.clear();
        globalErrorPages.clear();

        List<GatewayRoute> routes = routeMapper.selectList(
                new LambdaQueryWrapper<GatewayRoute>().eq(GatewayRoute::getEnabled, 1));
        for (GatewayRoute route : routes) {
            RouteRuntimeConfig config = buildRuntimeConfig(route);
            routeByKey.put(route.getRouteId(), config);
        }

        List<GatewayErrorConfig> globalErrors = errorConfigMapper.selectList(new LambdaQueryWrapper<>());
        for (GatewayErrorConfig error : globalErrors) {
            globalErrorPages.put(ErrorCodeUtils.normalizeCategory(error.getErrorCode()), error.getPageUrl());
        }
        loadBalancerSelector.retainRoutes(routeByKey.keySet());
        log.info("Route config cache refreshed: {} routes, {} global error pages",
                routeByKey.size(), globalErrorPages.size());
    }

    @Override
    public RouteRuntimeConfig getByRouteId(String routeId) {
        return routeByKey.get(routeId);
    }

    @Override
    public Map<String, String> getGlobalErrorPages() {
        return Collections.unmodifiableMap(globalErrorPages);
    }

    @Override
    public String resolveErrorPage(String routeId, int statusCode) {
        String exactGlobal = globalErrorPages.get(String.valueOf(statusCode));
        if (exactGlobal != null) {
            return exactGlobal;
        }
        if (statusCode >= 500) {
            String page = globalErrorPages.get("5xx");
            return page != null ? page : ErrorCodeUtils.DEFAULT_5XX_PAGE;
        }
        if (statusCode >= 400) {
            String page = globalErrorPages.get("4xx");
            return page != null ? page : ErrorCodeUtils.DEFAULT_4XX_PAGE;
        }
        return null;
    }

    private RouteRuntimeConfig buildRuntimeConfig(GatewayRoute route) {
        List<GatewayRouteBackend> backends = backendMapper.selectList(
                new LambdaQueryWrapper<GatewayRouteBackend>()
                        .eq(GatewayRouteBackend::getRouteId, route.getId())
                        .eq(GatewayRouteBackend::getEnabled, 1)
                        .orderByDesc(GatewayRouteBackend::getWeight)
                        .orderByAsc(GatewayRouteBackend::getId));

        List<RouteRuntimeConfig.BackendNode> backendNodes = backends.stream()
                .map(b -> RouteRuntimeConfig.BackendNode.builder()
                        .id(b.getId())
                        .uri(b.getUri())
                        .weight(b.getWeight() == null ? 1 : b.getWeight())
                        .enabled(b.getEnabled() != null && b.getEnabled() == 1)
                        .build())
                .collect(Collectors.toList());

        return RouteRuntimeConfig.builder()
                .id(route.getId())
                .routeId(route.getRouteId())
                .pathPattern(route.getPathPattern())
                .pathMatchType(parsePathMatchType(route.getPathMatchType()))
                .sortOrder(route.getSortOrder())
                .protocol(parseEnum(route.getProtocol(), ProtocolType.HTTP))
                .stripPrefix(route.getStripPrefix() == null ? 0 : route.getStripPrefix())
                .rewritePathRegex(resolveRewriteRegex(route))
                .rewritePathReplacement(resolveRewriteReplacement(route))
                .loadBalanceMode(parseEnum(route.getLoadBalanceMode(), LoadBalanceMode.ROUND_ROBIN))
                .sessionSticky(route.getSessionSticky() != null && route.getSessionSticky() == 1)
                .enabled(route.getEnabled() != null && route.getEnabled() == 1)
                .authEnabled(route.getAuthEnabled() != null && route.getAuthEnabled() == 1)
                .authType(parseEnum(route.getAuthType(), AuthType.HTTP))
                .tokenHeader(route.getTokenHeader() == null ? "Authorization" : route.getTokenHeader())
                .tokenQueryParam(route.getTokenQueryParam())
                .tokenCookie(route.getTokenCookie())
                .upstreamAuthUrl(route.getUpstreamAuthUrl())
                .upstreamRpcAuthService(route.getUpstreamRpcAuthService())
                .tokenRevokeAuthToken(route.getTokenRevokeAuthToken())
                .loginUrl(route.getLoginUrl())
                .returnUrlParam(route.getReturnUrlParam() == null ? "returnUrl" : route.getReturnUrlParam())
                .authExcludePaths(parseExcludePaths(route.getAuthExcludePaths()))
                .authHostWhitelist(parseStringList(route.getAuthHostWhitelist()))
                .forwardHeaderNames(parseStringList(route.getForwardHeaderNames()))
                .customRequestHeaders(parseStringMap(route.getCustomRequestHeaders()))
                .ignoreSslVerification(route.getIgnoreSslVerification() != null && route.getIgnoreSslVerification() == 1)
                .connectTimeoutMs(route.getConnectTimeoutMs())
                .readTimeoutMs(route.getReadTimeoutMs())
                .sendTimeoutMs(route.getSendTimeoutMs())
                .maxClientBodyBytes(route.getMaxClientBodyBytes())
                .responseCompressionEnabled(route.getResponseCompressionEnabled() != null
                        && route.getResponseCompressionEnabled() == 1)
                .responseCompressionMinBytes(route.getResponseCompressionMinBytes())
                .responseCompressionContentTypes(parseStringList(route.getResponseCompressionContentTypes()))
                .backends(backendNodes)
                .build();
    }

    private List<String> parseExcludePaths(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            log.warn("Failed to parse auth exclude paths: {}", json);
            return List.of();
        }
    }

    private String resolveRewriteRegex(GatewayRoute route) {
        String regex = route.getRewritePathRegex();
        if (!StringUtils.hasText(regex) || regex.startsWith("^")) {
            return regex;
        }
        PathRewriteUtils.LegacyRewrite legacy = PathRewriteUtils.toLegacyRegexForm(regex, route.getRewritePathReplacement());
        return legacy == null ? regex : legacy.regex();
    }

    private String resolveRewriteReplacement(GatewayRoute route) {
        String regex = route.getRewritePathRegex();
        String replacement = route.getRewritePathReplacement();
        if (!StringUtils.hasText(regex) || regex.startsWith("^")) {
            return replacement;
        }
        PathRewriteUtils.LegacyRewrite legacy = PathRewriteUtils.toLegacyRegexForm(regex, replacement);
        return legacy == null ? replacement : legacy.replacement();
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            log.warn("Failed to parse string list: {}", json);
            return List.of();
        }
    }

    private Map<String, String> parseStringMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return JSONUtil.toBean(json, Map.class);
        } catch (Exception e) {
            log.warn("Failed to parse string map: {}", json);
            return Map.of();
        }
    }

    private <T extends Enum<T>> T parseEnum(String value, T defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            @SuppressWarnings("unchecked")
            Class<T> enumClass = (Class<T>) defaultValue.getClass();
            return Enum.valueOf(enumClass, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return defaultValue;
        }
    }

    private PathMatchType parsePathMatchType(String value) {
        return parseEnum(value, PathMatchType.PREFIX);
    }
}
