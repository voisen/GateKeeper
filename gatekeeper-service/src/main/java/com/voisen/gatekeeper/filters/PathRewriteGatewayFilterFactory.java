package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.PathRewriteUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@Slf4j
@Component
public class PathRewriteGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;

    public PathRewriteGatewayFilterFactory(IRouteConfigCache routeConfigCache) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
            if (route == null) {
                return chain.filter(exchange);
            }
            RouteRuntimeConfig runtimeConfig = routeConfigCache.getByRouteId(route.getId());
            if (runtimeConfig == null) {
                return chain.filter(exchange);
            }

            String regex = runtimeConfig.getRewritePathRegex();
            String replacement = runtimeConfig.getRewritePathReplacement();
            if (!StringUtils.hasText(regex) || replacement == null) {
                return chain.filter(exchange);
            }

            String path = exchange.getRequest().getURI().getRawPath();
            if (!StringUtils.hasText(path)) {
                return chain.filter(exchange);
            }

            String newPath;
            try {
                newPath = PathRewriteUtils.rewritePath(path, regex, replacement);
            } catch (Exception e) {
                log.warn("Path rewrite failed for route {}: {}", route.getId(), e.getMessage());
                return chain.filter(exchange);
            }
            if (newPath.equals(path)) {
                return chain.filter(exchange);
            }

            ServerHttpRequest request = exchange.getRequest().mutate().path(newPath).build();
            return chain.filter(exchange.mutate().request(request).build());
        };
    }
}
