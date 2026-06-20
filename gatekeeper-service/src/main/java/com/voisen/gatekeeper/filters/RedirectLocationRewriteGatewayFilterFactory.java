package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.enums.ProtocolType;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.RedirectLocationRewriteUtils;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

/**
 * 改写上游 3xx 响应 Location，使重定向指向网关对外地址及路由根路径。
 */
@Slf4j
@Component
public class RedirectLocationRewriteGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;

    public RedirectLocationRewriteGatewayFilterFactory(IRouteConfigCache routeConfigCache) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            log.debug("====> 请求地址: {}", exchange.getRequest().getURI());
            Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
            if (route == null) {
                return chain.filter(exchange);
            }
            RouteRuntimeConfig runtimeConfig = resolveRuntimeConfig(exchange, route);
            if (runtimeConfig == null || runtimeConfig.getProtocol() == ProtocolType.RPC) {
                return chain.filter(exchange);
            }

            ServerHttpResponse originalResponse = exchange.getResponse();
            ServerHttpResponseDecorator decorated = new ServerHttpResponseDecorator(originalResponse) {
                @Override
                public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                    RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, runtimeConfig);
                    return super.writeWith(body);
                }
            };
            decorated.beforeCommit(() -> {
                RedirectLocationRewriteUtils.rewriteIfNeeded(exchange, runtimeConfig);
                return Mono.empty();
            });
            return chain.filter(exchange.mutate().response(decorated).build());
        };
    }

    private RouteRuntimeConfig resolveRuntimeConfig(ServerWebExchange exchange, Route route) {
        RouteRuntimeConfig runtimeConfig = exchange.getAttribute(GatewayConstants.ROUTE_CONFIG_ATTR);
        if (runtimeConfig != null) {
            return runtimeConfig;
        }
        return routeConfigCache.getByRouteId(route.getId());
    }
}
