package com.voisen.gatekeeper.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.dto.RouteCreateRequest;
import com.voisen.gatekeeper.dto.RouteExportDocument;
import com.voisen.gatekeeper.dto.RouteImportRequest;
import com.voisen.gatekeeper.dto.RouteImportResult;
import com.voisen.gatekeeper.dto.RouteReorderRequest;
import com.voisen.gatekeeper.dto.RouteResponse;
import com.voisen.gatekeeper.entity.GatewayRoute;
import com.voisen.gatekeeper.entity.GatewayRouteBackend;
import com.voisen.gatekeeper.enums.PathMatchType;
import com.voisen.gatekeeper.mapper.GatewayRouteBackendMapper;
import com.voisen.gatekeeper.mapper.GatewayRouteMapper;
import com.voisen.gatekeeper.service.IDynamicRouteService;
import com.voisen.gatekeeper.service.IGatewayRouteConfigService;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.PathRewriteUtils;
import com.voisen.gatekeeper.util.HeaderConfigUtils;
import com.voisen.gatekeeper.util.PathPatternUtils;
import com.voisen.gatekeeper.util.RoutePathValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 网关路由配置管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class GatewayRouteConfigServiceImpl implements IGatewayRouteConfigService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GatewayRouteMapper routeMapper;
    private final GatewayRouteBackendMapper backendMapper;
    private final IRouteConfigCache routeConfigCache;
    private final IDynamicRouteService dynamicRouteService;

    @Override
    public List<RouteResponse> listRoutes() {
        List<GatewayRoute> routes = routeMapper.selectList(
                new LambdaQueryWrapper<GatewayRoute>()
                        .orderByAsc(GatewayRoute::getSortOrder)
                        .orderByAsc(GatewayRoute::getId));
        routes.sort(DynamicRouteServiceImpl.routeMatchComparator());
        List<RouteResponse> responses = new ArrayList<>();
        for (GatewayRoute route : routes) {
            responses.add(toResponse(route));
        }
        return responses;
    }

    @Override
    public RouteResponse getRoute(String routeId) {
        GatewayRoute route = findRouteOrThrow(routeId);
        return toResponse(route);
    }

    @Override
    @Transactional
    public RouteResponse createRoute(RouteCreateRequest request) {
        validateRouteRequest(request);
        if (routeMapper.selectCount(new LambdaQueryWrapper<GatewayRoute>()
                .eq(GatewayRoute::getRouteId, request.getRouteId())) > 0) {
            throw new IllegalArgumentException("Route id already exists: " + request.getRouteId());
        }
        GatewayRoute route = toEntity(request);
        route.setCreatedAt(now());
        route.setUpdatedAt(now());
        route.setSortOrder(resolveSortOrderForCreate(request));
        routeMapper.insert(route);
        saveBackends(route.getId(), request.getBackends());
        refreshRuntime();
        return toResponse(route);
    }

    @Override
    @Transactional
    public RouteResponse updateRoute(String routeId, RouteCreateRequest request) {
        validateRouteRequest(request);
        GatewayRoute existing = findRouteOrThrow(routeId);
        GatewayRoute route = toEntity(request);
        route.setId(existing.getId());
        route.setRouteId(routeId);
        route.setCreatedAt(existing.getCreatedAt());
        route.setUpdatedAt(now());
        route.setSortOrder(existing.getSortOrder());
        routeMapper.updateById(route);

        backendMapper.delete(new LambdaQueryWrapper<GatewayRouteBackend>()
                .eq(GatewayRouteBackend::getRouteId, existing.getId()));
        saveBackends(existing.getId(), request.getBackends());
        refreshRuntime();
        return toResponse(routeMapper.selectById(existing.getId()));
    }

    @Override
    @Transactional
    public void deleteRoute(String routeId) {
        deleteRouteWithoutRefresh(routeId);
        refreshRuntime();
    }

    @Override
    @Transactional
    public void deleteRoutes(List<String> routeIds) {
        if (routeIds == null || routeIds.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的路由");
        }
        List<String> normalized = routeIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的路由");
        }
        for (String routeId : normalized) {
            deleteRouteWithoutRefresh(routeId);
        }
        refreshRuntime();
    }

    private void deleteRouteWithoutRefresh(String routeId) {
        GatewayRoute route = findRouteOrThrow(routeId);
        backendMapper.delete(new LambdaQueryWrapper<GatewayRouteBackend>()
                .eq(GatewayRouteBackend::getRouteId, route.getId()));
        routeMapper.deleteById(route.getId());
    }

    @Override
    @Transactional
    public RouteResponse updateRouteStatus(String routeId, boolean enabled) {
        GatewayRoute route = findRouteOrThrow(routeId);
        route.setEnabled(enabled ? 1 : 0);
        route.setUpdatedAt(now());
        routeMapper.updateById(route);
        refreshRuntime();
        return toResponse(routeMapper.selectById(route.getId()));
    }

    @Override
    public void refreshRuntime() {
        routeConfigCache.refresh();
        dynamicRouteService.refreshRoutes();
    }

    @Override
    public RouteExportDocument exportRoutes(List<String> routeIds) {
        List<RouteResponse> all = listRoutes();
        Set<String> filter = routeIds == null || routeIds.isEmpty()
                ? null
                : new HashSet<>(routeIds);
        List<RouteCreateRequest> routes = all.stream()
                .filter(route -> filter == null || filter.contains(route.getRouteId()))
                .map(this::toCreateRequest)
                .toList();
        return RouteExportDocument.builder()
                .version(1)
                .exportedAt(now())
                .routes(routes)
                .build();
    }

    @Override
    @Transactional
    public RouteImportResult importRoutes(RouteImportRequest request) {
        int created = 0;
        int updated = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        for (RouteCreateRequest route : request.getRoutes()) {
            try {
                validateRouteRequest(route);
                boolean exists = routeMapper.selectCount(new LambdaQueryWrapper<GatewayRoute>()
                        .eq(GatewayRoute::getRouteId, route.getRouteId())) > 0;
                if (exists && !request.isOverwrite()) {
                    skipped++;
                    continue;
                }
                if (exists) {
                    updateRoute(route.getRouteId(), route);
                    updated++;
                } else {
                    createRoute(route);
                    created++;
                }
            } catch (Exception e) {
                errors.add(route.getRouteId() + ": " + e.getMessage());
            }
        }

        return RouteImportResult.builder()
                .created(created)
                .updated(updated)
                .skipped(skipped)
                .errors(errors.isEmpty() ? List.of() : errors)
                .build();
    }

    @Override
    @Transactional
    public void reorderRoutes(RouteReorderRequest request) {
        List<String> routeIds = request.getRouteIds().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (routeIds.isEmpty()) {
            throw new IllegalArgumentException("routeIds must not be empty");
        }
        List<GatewayRoute> allRoutes = routeMapper.selectList(new LambdaQueryWrapper<>());
        Map<String, GatewayRoute> routeMap = new HashMap<>();
        for (GatewayRoute route : allRoutes) {
            routeMap.put(route.getRouteId(), route);
        }
        for (String routeId : routeIds) {
            if (!routeMap.containsKey(routeId)) {
                throw new IllegalArgumentException("Route not found: " + routeId);
            }
        }
        List<GatewayRoute> nonRoot = new ArrayList<>();
        List<GatewayRoute> root = new ArrayList<>();
        for (GatewayRoute route : allRoutes) {
            if (PathPatternUtils.isRootPath(route.getPathPattern())) {
                root.add(route);
            } else {
                nonRoot.add(route);
            }
        }
        Map<String, Integer> orderMap = new HashMap<>();
        int order = 0;
        for (String routeId : routeIds) {
            GatewayRoute route = routeMap.get(routeId);
            if (route != null && !PathPatternUtils.isRootPath(route.getPathPattern())) {
                orderMap.put(routeId, order++);
            }
        }
        for (GatewayRoute route : nonRoot) {
            if (!orderMap.containsKey(route.getRouteId())) {
                orderMap.put(route.getRouteId(), order++);
            }
        }
        for (GatewayRoute route : root) {
            orderMap.put(route.getRouteId(), order++);
        }
        String updatedAt = now();
        for (Map.Entry<String, Integer> entry : orderMap.entrySet()) {
            GatewayRoute route = routeMap.get(entry.getKey());
            route.setSortOrder(entry.getValue());
            route.setUpdatedAt(updatedAt);
            routeMapper.updateById(route);
        }
        refreshRuntime();
    }

    private RouteCreateRequest toCreateRequest(RouteResponse response) {
        RouteCreateRequest request = new RouteCreateRequest();
        request.setRouteId(response.getRouteId());
        request.setName(response.getName());
        request.setPathPattern(response.getPathPattern());
        request.setPathMatchType(response.getPathMatchType());
        request.setSortOrder(response.getSortOrder());
        request.setProtocol(response.getProtocol());
        request.setStripPrefix(response.getStripPrefix());
        request.setRewritePathRegex(response.getRewritePathRegex());
        request.setRewritePathReplacement(response.getRewritePathReplacement());
        request.setLoadBalanceMode(response.getLoadBalanceMode());
        request.setSessionSticky(response.getSessionSticky());
        request.setEnabled(response.getEnabled());
        request.setAuthEnabled(response.getAuthEnabled());
        request.setAuthType(response.getAuthType());
        request.setTokenHeader(response.getTokenHeader());
        request.setTokenQueryParam(response.getTokenQueryParam());
        request.setTokenCookie(response.getTokenCookie());
        request.setUpstreamAuthUrl(response.getUpstreamAuthUrl());
        request.setUpstreamRpcAuthService(response.getUpstreamRpcAuthService());
        request.setTokenRevokeAuthToken(response.getTokenRevokeAuthToken());
        request.setLoginUrl(response.getLoginUrl());
        request.setReturnUrlParam(response.getReturnUrlParam());
        request.setAuthExcludePaths(response.getAuthExcludePaths());
        request.setAuthHostWhitelist(response.getAuthHostWhitelist());
        request.setForwardHeaderNames(response.getForwardHeaderNames());
        request.setCustomRequestHeaders(response.getCustomRequestHeaders());
        request.setIgnoreSslVerification(response.getIgnoreSslVerification());
        request.setConnectTimeoutMs(response.getConnectTimeoutMs());
        request.setReadTimeoutMs(response.getReadTimeoutMs());
        request.setSendTimeoutMs(response.getSendTimeoutMs());
        request.setMaxClientBodyBytes(response.getMaxClientBodyBytes());
        request.setResponseCompressionEnabled(response.getResponseCompressionEnabled());
        request.setResponseCompressionMinBytes(response.getResponseCompressionMinBytes());
        request.setResponseCompressionContentTypes(response.getResponseCompressionContentTypes());
        request.setBackends(response.getBackends().stream()
                .map(b -> {
                    RouteCreateRequest.BackendRequest backend = new RouteCreateRequest.BackendRequest();
                    backend.setUri(b.getUri());
                    backend.setWeight(b.getWeight());
                    backend.setEnabled(b.getEnabled());
                    backend.setSortOrder(b.getSortOrder());
                    return backend;
                })
                .toList());
        return request;
    }

    private void validateRouteRequest(RouteCreateRequest request) {
        RoutePathValidator.validateRoutePath(request.getPathPattern(), request.getPathMatchType());
        RoutePathValidator.validateAuthExcludePaths(request.getAuthExcludePaths());
        if (StringUtils.hasText(request.getRewritePathRegex())) {
            if (request.getRewritePathReplacement() == null) {
                throw new IllegalArgumentException("rewritePathReplacement is required when rewritePathRegex is set");
            }
            try {
                PathRewriteUtils.validateRegex(request.getRewritePathRegex().trim());
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid rewritePathRegex: " + e.getMessage());
            }
        }
        validateTimeoutSettings(request);
        validateCompressionSettings(request);
    }

    private void validateCompressionSettings(RouteCreateRequest request) {
        if (!Boolean.TRUE.equals(request.getResponseCompressionEnabled())) {
            return;
        }
        if (request.getResponseCompressionMinBytes() == null) {
            throw new IllegalArgumentException("responseCompressionMinBytes is required when response compression is enabled");
        }
        if (request.getResponseCompressionMinBytes() <= 0) {
            throw new IllegalArgumentException("responseCompressionMinBytes must be positive when response compression is enabled");
        }
        if (request.getResponseCompressionContentTypes() != null) {
            for (String type : request.getResponseCompressionContentTypes()) {
                if (!StringUtils.hasText(type)) {
                    throw new IllegalArgumentException("responseCompressionContentTypes must not contain blank values");
                }
            }
        }
    }

    private void validateTimeoutSettings(RouteCreateRequest request) {
        validatePositiveTimeout(request.getConnectTimeoutMs(), "connectTimeoutMs");
        validatePositiveTimeout(request.getReadTimeoutMs(), "readTimeoutMs");
        validatePositiveTimeout(request.getSendTimeoutMs(), "sendTimeoutMs");
        if (request.getMaxClientBodyBytes() != null && request.getMaxClientBodyBytes() <= 0) {
            throw new IllegalArgumentException("maxClientBodyBytes must be positive when set");
        }
    }

    private void validatePositiveTimeout(Integer value, String field) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException(field + " must be positive when set");
        }
    }

    private GatewayRoute findRouteOrThrow(String routeId) {
        GatewayRoute route = routeMapper.selectOne(new LambdaQueryWrapper<GatewayRoute>()
                .eq(GatewayRoute::getRouteId, routeId));
        if (route == null) {
            throw new IllegalArgumentException("Route not found: " + routeId);
        }
        return route;
    }

    private void saveBackends(Long routeDbId, List<RouteCreateRequest.BackendRequest> backends) {
        if (backends == null) {
            return;
        }
        List<RouteCreateRequest.BackendRequest> sorted = new ArrayList<>(backends);
        sorted.sort(Comparator
                .comparing((RouteCreateRequest.BackendRequest b) -> b.getWeight() == null ? 1 : b.getWeight())
                .reversed());
        int order = 0;
        for (RouteCreateRequest.BackendRequest backend : sorted) {
            GatewayRouteBackend entity = new GatewayRouteBackend();
            entity.setRouteId(routeDbId);
            entity.setUri(backend.getUri());
            entity.setWeight(backend.getWeight() == null ? 1 : backend.getWeight());
            entity.setEnabled(Boolean.FALSE.equals(backend.getEnabled()) ? 0 : 1);
            entity.setSortOrder(order++);
            backendMapper.insert(entity);
        }
    }

    private GatewayRoute toEntity(RouteCreateRequest request) {
        GatewayRoute route = new GatewayRoute();
        route.setRouteId(request.getRouteId());
        route.setName(request.getName());
        route.setPathPattern(request.getPathPattern());
        route.setPathMatchType(normalizePathMatchType(request.getPathMatchType()));
        route.setProtocol(defaultString(request.getProtocol(), "HTTP"));
        route.setStripPrefix(request.getStripPrefix() == null ? 0 : request.getStripPrefix());
        if (StringUtils.hasText(request.getRewritePathRegex())) {
            route.setRewritePathRegex(request.getRewritePathRegex().trim());
            route.setRewritePathReplacement(
                    request.getRewritePathReplacement() == null ? "" : request.getRewritePathReplacement().trim());
        } else {
            route.setRewritePathRegex(null);
            route.setRewritePathReplacement(null);
        }
        route.setLoadBalanceMode(defaultString(request.getLoadBalanceMode(), "ROUND_ROBIN"));
        route.setSessionSticky(Boolean.TRUE.equals(request.getSessionSticky()) ? 1 : 0);
        route.setEnabled(Boolean.FALSE.equals(request.getEnabled()) ? 0 : 1);
        route.setAuthEnabled(Boolean.TRUE.equals(request.getAuthEnabled()) ? 1 : 0);
        route.setAuthType(request.getAuthType());
        route.setTokenHeader(defaultString(request.getTokenHeader(), "Authorization"));
        route.setTokenQueryParam(request.getTokenQueryParam());
        route.setTokenCookie(request.getTokenCookie());
        route.setUpstreamAuthUrl(request.getUpstreamAuthUrl());
        route.setUpstreamRpcAuthService(request.getUpstreamRpcAuthService());
        route.setTokenRevokeAuthToken(request.getTokenRevokeAuthToken());
        route.setLoginUrl(request.getLoginUrl());
        route.setReturnUrlParam(defaultString(request.getReturnUrlParam(), "returnUrl"));
        route.setAuthExcludePaths(toJson(request.getAuthExcludePaths()));
        route.setAuthHostWhitelist(toJson(request.getAuthHostWhitelist()));
        route.setForwardHeaderNames(toJson(HeaderConfigUtils.dedupeHeaderNames(request.getForwardHeaderNames())));
        route.setCustomRequestHeaders(toJsonMap(HeaderConfigUtils.dedupeCustomHeaders(request.getCustomRequestHeaders())));
        route.setIgnoreSslVerification(Boolean.TRUE.equals(request.getIgnoreSslVerification()) ? 1 : 0);
        route.setConnectTimeoutMs(normalizeTimeout(request.getConnectTimeoutMs()));
        route.setReadTimeoutMs(normalizeTimeout(request.getReadTimeoutMs()));
        route.setSendTimeoutMs(normalizeTimeout(request.getSendTimeoutMs()));
        route.setMaxClientBodyBytes(normalizeBodyLimit(request.getMaxClientBodyBytes()));
        route.setResponseCompressionEnabled(Boolean.TRUE.equals(request.getResponseCompressionEnabled()) ? 1 : 0);
        route.setResponseCompressionMinBytes(Boolean.TRUE.equals(request.getResponseCompressionEnabled())
                ? normalizeCompressionMinBytes(request.getResponseCompressionMinBytes())
                : null);
        route.setResponseCompressionContentTypes(Boolean.TRUE.equals(request.getResponseCompressionEnabled())
                ? toJson(normalizeContentTypes(request.getResponseCompressionContentTypes()))
                : null);
        return route;
    }

    private Integer normalizeTimeout(Integer value) {
        return value == null || value <= 0 ? null : value;
    }

    private Long normalizeBodyLimit(Long value) {
        return value == null || value <= 0 ? null : value;
    }

    private Integer normalizeCompressionMinBytes(Integer value) {
        return value == null || value <= 0 ? null : value;
    }

    private List<String> normalizeContentTypes(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        List<String> normalized = values.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        return normalized.isEmpty() ? null : normalized;
    }

    private RouteResponse toResponse(GatewayRoute route) {
        List<GatewayRouteBackend> backends = backendMapper.selectList(
                new LambdaQueryWrapper<GatewayRouteBackend>()
                        .eq(GatewayRouteBackend::getRouteId, route.getId())
                        .orderByDesc(GatewayRouteBackend::getWeight)
                        .orderByAsc(GatewayRouteBackend::getId));

        return RouteResponse.builder()
                .id(route.getId())
                .routeId(route.getRouteId())
                .name(route.getName())
                .pathPattern(route.getPathPattern())
                .pathMatchType(route.getPathMatchType())
                .sortOrder(route.getSortOrder())
                .protocol(route.getProtocol())
                .stripPrefix(route.getStripPrefix())
                .rewritePathRegex(route.getRewritePathRegex())
                .rewritePathReplacement(route.getRewritePathReplacement())
                .loadBalanceMode(route.getLoadBalanceMode())
                .sessionSticky(route.getSessionSticky() != null && route.getSessionSticky() == 1)
                .enabled(route.getEnabled() != null && route.getEnabled() == 1)
                .authEnabled(route.getAuthEnabled() != null && route.getAuthEnabled() == 1)
                .authType(route.getAuthType())
                .tokenHeader(route.getTokenHeader())
                .tokenQueryParam(route.getTokenQueryParam())
                .tokenCookie(route.getTokenCookie())
                .upstreamAuthUrl(route.getUpstreamAuthUrl())
                .upstreamRpcAuthService(route.getUpstreamRpcAuthService())
                .tokenRevokeAuthToken(route.getTokenRevokeAuthToken())
                .loginUrl(route.getLoginUrl())
                .returnUrlParam(route.getReturnUrlParam())
                .authExcludePaths(fromJson(route.getAuthExcludePaths()))
                .authHostWhitelist(fromJson(route.getAuthHostWhitelist()))
                .forwardHeaderNames(fromJson(route.getForwardHeaderNames()))
                .customRequestHeaders(fromJsonMap(route.getCustomRequestHeaders()))
                .ignoreSslVerification(route.getIgnoreSslVerification() != null && route.getIgnoreSslVerification() == 1)
                .connectTimeoutMs(route.getConnectTimeoutMs())
                .readTimeoutMs(route.getReadTimeoutMs())
                .sendTimeoutMs(route.getSendTimeoutMs())
                .maxClientBodyBytes(route.getMaxClientBodyBytes())
                .responseCompressionEnabled(route.getResponseCompressionEnabled() != null
                        && route.getResponseCompressionEnabled() == 1)
                .responseCompressionMinBytes(route.getResponseCompressionMinBytes())
                .responseCompressionContentTypes(fromJson(route.getResponseCompressionContentTypes()))
                .backends(backends.stream().map(b -> RouteResponse.BackendResponse.builder()
                        .id(b.getId())
                        .uri(b.getUri())
                        .weight(b.getWeight())
                        .enabled(b.getEnabled() != null && b.getEnabled() == 1)
                        .sortOrder(b.getSortOrder())
                        .build()).toList())
                .build();
    }

    private String toJson(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "[]";
        }
        return JSONUtil.toJsonStr(values);
    }

    private List<String> fromJson(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        return JSONUtil.toList(json, String.class);
    }

    private Map<String, String> fromJsonMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        @SuppressWarnings("unchecked")
        Map<String, String> map = JSONUtil.toBean(json, Map.class);
        return map == null ? Map.of() : map;
    }

    private String toJsonMap(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return "{}";
        }
        return JSONUtil.toJsonStr(values);
    }

    private String defaultString(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    private int resolveSortOrderForCreate(RouteCreateRequest request) {
        if (request.getSortOrder() != null) {
            return request.getSortOrder();
        }
        if (PathPatternUtils.isRootPath(request.getPathPattern())) {
            Integer max = routeMapper.selectList(new LambdaQueryWrapper<>()).stream()
                    .map(GatewayRoute::getSortOrder)
                    .filter(v -> v != null)
                    .max(Integer::compareTo)
                    .orElse(-1);
            return max + 1;
        }
        List<GatewayRoute> routes = routeMapper.selectList(new LambdaQueryWrapper<>());
        int maxNonRoot = routes.stream()
                .filter(r -> !PathPatternUtils.isRootPath(r.getPathPattern()))
                .map(GatewayRoute::getSortOrder)
                .filter(v -> v != null)
                .max(Integer::compareTo)
                .orElse(-1);
        return maxNonRoot + 1;
    }

    private String normalizePathMatchType(String value) {
        if (!StringUtils.hasText(value)) {
            return PathMatchType.PREFIX.name();
        }
        try {
            return PathMatchType.valueOf(value.trim().toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid pathMatchType: " + value);
        }
    }
}
