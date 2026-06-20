package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

@Component
public class RpcForwardGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    public RpcForwardGatewayFilterFactory() {
        super(Object.class);
    }

    @Override
    public GatewayFilter apply(Object config) {
        GatewayFilter filter = (exchange, chain) -> {
            RouteRuntimeConfig runtimeConfig = exchange.getAttribute(GatewayConstants.ROUTE_CONFIG_ATTR);
            if (runtimeConfig == null) {
                return chain.filter(exchange);
            }
            ServerHttpRequest original = exchange.getRequest();
            ServerHttpRequest request = original.mutate()
                    .header("X-Gateway-Protocol", "RPC")
                    .header("X-RPC-Path", original.getURI().getRawPath())
                    .header("X-RPC-Method", original.getMethod().name())
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        };
        return new OrderedGatewayFilter(filter, RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER + 2);
    }
}
