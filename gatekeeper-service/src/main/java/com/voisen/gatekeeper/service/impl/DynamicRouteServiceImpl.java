package com.voisen.gatekeeper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.entity.GatewayRoute;
import com.voisen.gatekeeper.enums.PathMatchType;
import com.voisen.gatekeeper.enums.ProtocolType;
import com.voisen.gatekeeper.mapper.GatewayRouteMapper;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IDynamicRouteService;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.PathPatternUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.cloud.gateway.filter.FilterDefinition;
import org.springframework.cloud.gateway.handler.predicate.PredicateDefinition;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.cloud.gateway.route.RouteDefinitionWriter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.cloud.gateway.support.RouteMetadataUtils.CONNECT_TIMEOUT_ATTR;
import static org.springframework.cloud.gateway.support.RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR;

/**
 * 动态路由服务实现，将数据库路由同步到 Spring Cloud Gateway 路由表。
 */
@Slf4j
@Service
@RequiredArgsConstructor
@DependsOn("routeConfigCache")
public class DynamicRouteServiceImpl implements IDynamicRouteService {

    private final RouteDefinitionWriter routeWriter;
    private final RouteDefinitionLocator routeDefinitionLocator;
    private final ApplicationEventPublisher eventPublisher;
    private final IRouteConfigCache routeConfigCache;
    private final GatewayRouteMapper routeMapper;

    @PostConstruct
    void loadOnStartup() {
        refreshRoutes();
    }

    @Override
    public void refreshRoutes() {
        routeDefinitionLocator.getRouteDefinitions()
                .flatMap(def -> routeWriter.delete(Mono.just(def.getId())))
                .thenMany(Flux.defer(this::loadRouteDefinitions))
                .flatMap(def -> routeWriter.save(Mono.just(def))
                        .doOnSuccess(v -> log.info("Registered route '{}' order={}", def.getId(), def.getOrder())))
                .then(Mono.fromRunnable(() -> eventPublisher.publishEvent(new RefreshRoutesEvent(this))))
                .subscribe(
                        null,
                        err -> log.error("Failed to refresh routes: {}", err.getMessage(), err),
                        () -> log.info("Gateway routes refreshed")
                );
    }

    private Flux<RouteDefinition> loadRouteDefinitions() {
        List<GatewayRoute> routes = routeMapper.selectList(
                new LambdaQueryWrapper<GatewayRoute>().eq(GatewayRoute::getEnabled, 1));
        routes.sort(routeMatchComparator());

        List<RouteDefinition> definitions = new ArrayList<>();
        int order = 0;
        for (GatewayRoute route : routes) {
            RouteRuntimeConfig config = routeConfigCache.getByRouteId(route.getRouteId());
            if (config == null) {
                continue;
            }
            RouteDefinition routeDef = buildRouteDefinition(config);
            routeDef.setOrder(order++);
            definitions.add(routeDef);
        }
        return Flux.fromIterable(definitions);
    }

    /**
     * 按 nginx 语义排序：用户自定义顺序优先，{@code /} 兜底路由始终最后。
     * {@code /gatekeeper-admin} 由静态资源路由单独处理，不在此列表中。
     */
    static Comparator<GatewayRoute> routeMatchComparator() {
        return (a, b) -> {
            boolean aRoot = PathPatternUtils.isRootPath(a.getPathPattern());
            boolean bRoot = PathPatternUtils.isRootPath(b.getPathPattern());
            if (aRoot != bRoot) {
                return aRoot ? 1 : -1;
            }
            int sortA = a.getSortOrder() == null ? 0 : a.getSortOrder();
            int sortB = b.getSortOrder() == null ? 0 : b.getSortOrder();
            int cmp = Integer.compare(sortA, sortB);
            if (cmp != 0) {
                return cmp;
            }
            return Long.compare(a.getId(), b.getId());
        };
    }

    private RouteDefinition buildRouteDefinition(RouteRuntimeConfig config) {
        RouteDefinition routeDef = new RouteDefinition();
        routeDef.setId(config.getRouteId());
        routeDef.setUri(URI.create(GatewayConstants.PLACEHOLDER_URI));
        routeDef.setPredicates(buildPredicates(config));
        routeDef.setEnabled(config.isEnabled());
        routeDef.setMetadata(buildRouteMetadata(config));

        List<FilterDefinition> filters = new ArrayList<>();
        if (config.getMaxClientBodyBytes() != null && config.getMaxClientBodyBytes() > 0) {
            filters.add(new FilterDefinition("RequestBodyLimit"));
        }
        if (config.isAuthEnabled()) {
            filters.add(new FilterDefinition("RouteAuth"));
        }
        if (config.getStripPrefix() != null && config.getStripPrefix() > 0) {
            filters.add(new FilterDefinition("StripPrefix=" + config.getStripPrefix()));
        }
        if (StringUtils.hasText(config.getRewritePathRegex()) && config.getRewritePathReplacement() != null) {
            filters.add(new FilterDefinition("PathRewrite"));
        }
        filters.add(new FilterDefinition("LoadBalance"));
        if (config.getProtocol() == ProtocolType.RPC) {
            filters.add(new FilterDefinition("RpcForward"));
        }
        filters.add(new FilterDefinition("ForwardHeaders"));
        filters.add(new FilterDefinition("RedirectLocationRewrite"));
        filters.add(new FilterDefinition("ErrorPage"));
        if (config.isResponseCompressionEnabled()) {
            filters.add(new FilterDefinition("ResponseCompression"));
        }
        routeDef.setFilters(filters);
        return routeDef;
    }

    private List<PredicateDefinition> buildPredicates(RouteRuntimeConfig config) {
        PathMatchType matchType = config.getPathMatchType() == null ? PathMatchType.PREFIX : config.getPathMatchType();
        String pattern = config.getPathPattern();
        if (matchType == PathMatchType.REGEX || matchType == PathMatchType.REGEX_IGNORE_CASE) {
            PredicateDefinition predicate = new PredicateDefinition();
            predicate.setName("RegexPath");
            predicate.addArg("pattern", pattern);
            predicate.addArg("ignoreCase", String.valueOf(matchType == PathMatchType.REGEX_IGNORE_CASE));
            return List.of(predicate);
        }
        PredicateDefinition predicate = new PredicateDefinition();
        predicate.setName("NginxPath");
        predicate.addArg("pattern", pattern);
        predicate.addArg("matchType", matchType.name());
        return List.of(predicate);
    }

    private Map<String, Object> buildRouteMetadata(RouteRuntimeConfig config) {
        Map<String, Object> metadata = new HashMap<>();
        if (config.getConnectTimeoutMs() != null && config.getConnectTimeoutMs() > 0) {
            metadata.put(CONNECT_TIMEOUT_ATTR, config.getConnectTimeoutMs());
        }
        if (config.getReadTimeoutMs() != null && config.getReadTimeoutMs() > 0) {
            metadata.put(RESPONSE_TIMEOUT_ATTR, config.getReadTimeoutMs());
        }
        if (config.getSendTimeoutMs() != null && config.getSendTimeoutMs() > 0) {
            metadata.put(GatewayConstants.SEND_TIMEOUT_ATTR, config.getSendTimeoutMs());
        }
        return metadata;
    }
}
