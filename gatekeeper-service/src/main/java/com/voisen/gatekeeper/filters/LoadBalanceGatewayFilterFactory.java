package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.ILoadBalancerSelector;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpCookie;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@Component
public class LoadBalanceGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;
    private final ILoadBalancerSelector loadBalancerSelector;

    public LoadBalanceGatewayFilterFactory(IRouteConfigCache routeConfigCache,
                                           ILoadBalancerSelector loadBalancerSelector) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
        this.loadBalancerSelector = loadBalancerSelector;
    }

    @Override
    public GatewayFilter apply(Object config) {
        GatewayFilter filter = (exchange, chain) -> {
            Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
            if (route == null) {
                return chain.filter(exchange);
            }
            RouteRuntimeConfig runtimeConfig = routeConfigCache.getByRouteId(route.getId());
            if (runtimeConfig == null || runtimeConfig.getBackends() == null || runtimeConfig.getBackends().isEmpty()) {
                return chain.filter(exchange);
            }

            String sessionKey = resolveSessionKey(exchange, runtimeConfig);
            RouteRuntimeConfig.BackendNode backend = selectBackend(runtimeConfig, exchange, sessionKey);
            if (backend == null || !StringUtils.hasText(backend.getUri())) {
                return chain.filter(exchange);
            }

            URI targetUri = buildTargetUri(URI.create(backend.getUri()), exchange.getRequest().getURI());
            exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, targetUri);
            exchange.getAttributes().put(GatewayConstants.ROUTE_CONFIG_ATTR, runtimeConfig);
            exchange.getAttributes().put(GatewayConstants.SELECTED_BACKEND_ATTR, backend.getId());

            ServerWebExchange mutated = exchange;
            if (runtimeConfig.isSessionSticky() && backend.getId() != null) {
                String cookieName = GatewayConstants.STICKY_COOKIE_PREFIX + runtimeConfig.getRouteId();
                ResponseCookie cookie = ResponseCookie.from(cookieName, String.valueOf(backend.getId()))
                        .path("/")
                        .maxAge(Duration.ofHours(12))
                        .httpOnly(true)
                        .build();
                exchange.getResponse().addCookie(cookie);
            }
            return chain.filter(mutated);
        };
        // Must run after RouteToRequestUrlFilter, which overwrites GATEWAY_REQUEST_URL_ATTR from route URI.
        return new OrderedGatewayFilter(filter, RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER + 1);
    }

    private RouteRuntimeConfig.BackendNode selectBackend(RouteRuntimeConfig config,
                                                         ServerWebExchange exchange,
                                                         String sessionKey) {
        if (config.isSessionSticky()) {
            String cookieName = GatewayConstants.STICKY_COOKIE_PREFIX + config.getRouteId();
            HttpCookie stickyCookie = exchange.getRequest().getCookies().getFirst(cookieName);
            if (stickyCookie != null && StringUtils.hasText(stickyCookie.getValue())) {
                try {
                    long backendId = Long.parseLong(stickyCookie.getValue());
                    RouteRuntimeConfig.BackendNode sticky = config.getBackends().stream()
                            .filter(b -> b.isEnabled() && backendId == b.getId())
                            .findFirst()
                            .orElse(null);
                    if (sticky != null) {
                        return sticky;
                    }
                } catch (NumberFormatException ignored) {
                    // fall through to normal selection
                }
            }
        }
        return loadBalancerSelector.select(config, sessionKey);
    }

    private URI buildTargetUri(URI backendBase, URI requestUri) {
        String requestPath = requestUri.getRawPath();
        if (requestPath == null || requestPath.isBlank()) {
            requestPath = "/";
        }
        URI resolved = backendBase.resolve(requestPath.startsWith("/") ? requestPath.substring(1) : requestPath);
        UriComponentsBuilder builder = UriComponentsBuilder.fromUri(resolved);
        if (requestUri.getRawQuery() != null) {
            builder.query(requestUri.getRawQuery());
        }
        return builder.build(true).toUri();
    }

    private String resolveSessionKey(ServerWebExchange exchange, RouteRuntimeConfig config) {
        if (!config.isSessionSticky()) {
            return null;
        }
        String cookieName = GatewayConstants.STICKY_COOKIE_PREFIX + config.getRouteId();
        HttpCookie stickyCookie = exchange.getRequest().getCookies().getFirst(cookieName);
        if (stickyCookie != null && StringUtils.hasText(stickyCookie.getValue())) {
            return stickyCookie.getValue();
        }
        HttpCookie sessionCookie = exchange.getRequest().getCookies().getFirst("SESSION");
        if (sessionCookie != null && StringUtils.hasText(sessionCookie.getValue())) {
            return sessionCookie.getValue();
        }
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (StringUtils.hasText(authHeader)) {
            return authHeader;
        }
        return UUID.randomUUID().toString();
    }
}
