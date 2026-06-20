package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.support.GatewayErrorResponseWriter;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@Component
public class ErrorPageGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;
    private final GatewayErrorResponseWriter errorResponseWriter;

    public ErrorPageGatewayFilterFactory(IRouteConfigCache routeConfigCache,
                                         GatewayErrorResponseWriter errorResponseWriter) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
        this.errorResponseWriter = errorResponseWriter;
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            ServerHttpResponse originalResponse = exchange.getResponse();
            ServerHttpResponseDecorator decorated = new ServerHttpResponseDecorator(originalResponse) {
                @Override
                public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                    HttpStatus statusCode = HttpStatus.resolve(getStatusCode().value());
                    if (statusCode == null || statusCode.is2xxSuccessful()) {
                        return super.writeWith(body);
                    }
                    Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
                    String routeId = route == null ? null : route.getId();
                    String errorPage = routeConfigCache.resolveErrorPage(routeId, statusCode.value());
                    if (!StringUtils.hasText(errorPage)) {
                        if (statusCode.is4xxClientError() || statusCode.is5xxServerError()) {
                            return errorResponseWriter.writeHtml(
                                    exchange,
                                    statusCode.value(),
                                    exchange.getRequest().getURI().getPath());
                        }
                        return super.writeWith(body);
                    }
                    getHeaders().remove(org.springframework.http.HttpHeaders.CONTENT_LENGTH);
                    return errorResponseWriter.writeErrorResponse(exchange, statusCode.value(), errorPage);
                }
            };
            return chain.filter(exchange.mutate().response(decorated).build());
        };
    }
}
