package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.RouteToRequestUrlFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import com.voisen.gatekeeper.util.HeaderVariableResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ForwardHeadersGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    public ForwardHeadersGatewayFilterFactory() {
        super(Object.class);
    }

    @Override
    public GatewayFilter apply(Object config) {
        GatewayFilter filter = (exchange, chain) -> {
            RouteRuntimeConfig runtimeConfig = exchange.getAttribute(GatewayConstants.ROUTE_CONFIG_ATTR);
            if (runtimeConfig == null) {
                return chain.filter(exchange);
            }
            List<String> forwardNames = runtimeConfig.getForwardHeaderNames();
            Map<String, String> customHeaders = runtimeConfig.getCustomRequestHeaders();
            if (CollectionUtils.isEmpty(forwardNames) && CollectionUtils.isEmpty(customHeaders)) {
                return chain.filter(exchange);
            }

            ServerHttpRequest request = exchange.getRequest();
            ServerHttpRequest.Builder builder = request.mutate();

            if (!CollectionUtils.isEmpty(forwardNames)) {
                HttpHeaders filtered = new HttpHeaders();
                HttpHeaders original = request.getHeaders();
                for (String name : forwardNames) {
                    if (!StringUtils.hasText(name)) {
                        continue;
                    }
                    List<String> values = original.get(name);
                    if (values == null) {
                        values = original.get(name.toLowerCase(Locale.ROOT));
                    }
                    if (values != null) {
                        filtered.put(name, values);
                    }
                }
                builder.headers(headers -> {
                    headers.clear();
                    headers.addAll(filtered);
                });
            }

            if (!CollectionUtils.isEmpty(customHeaders)) {
                builder.headers(headers -> customHeaders.forEach((key, value) -> {
                    if (StringUtils.hasText(key) && value != null) {
                        headers.set(key, HeaderVariableResolver.resolve(value, exchange));
                    }
                }));
            }

            return chain.filter(exchange.mutate().request(builder.build()).build());
        };
        return new OrderedGatewayFilter(filter, RouteToRequestUrlFilter.ROUTE_TO_URL_FILTER_ORDER + 3);
    }
}
