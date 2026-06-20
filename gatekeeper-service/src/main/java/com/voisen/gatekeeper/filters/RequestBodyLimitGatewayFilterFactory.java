package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

/**
 * 按路由限制客户端请求体大小（类似 nginx client_max_body_size）。
 */
@Component
public class RequestBodyLimitGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;

    public RequestBodyLimitGatewayFilterFactory(IRouteConfigCache routeConfigCache) {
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
            if (runtimeConfig == null || runtimeConfig.getMaxClientBodyBytes() == null
                    || runtimeConfig.getMaxClientBodyBytes() <= 0) {
                return chain.filter(exchange);
            }

            long maxBytes = runtimeConfig.getMaxClientBodyBytes();
            long contentLength = exchange.getRequest().getHeaders().getContentLength();
            if (contentLength > 0 && contentLength > maxBytes) {
                return rejectTooLarge(exchange);
            }

            if (contentLength >= 0) {
                return chain.filter(exchange);
            }

            ServerHttpRequest decorated = new ServerHttpRequestDecorator(exchange.getRequest()) {
                @Override
                public Flux<DataBuffer> getBody() {
                    AtomicLong total = new AtomicLong();
                    return super.getBody()
                            .handle((buffer, sink) -> {
                                long next = total.addAndGet(buffer.readableByteCount());
                                if (next > maxBytes) {
                                    DataBufferUtils.release(buffer);
                                    sink.error(new PayloadTooLargeException());
                                    return;
                                }
                                sink.next(buffer);
                            });
                }
            };
            return chain.filter(exchange.mutate().request(decorated).build())
                    .onErrorResume(PayloadTooLargeException.class, ex -> rejectTooLarge(exchange));
        };
    }

    private Mono<Void> rejectTooLarge(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.PAYLOAD_TOO_LARGE);
        return exchange.getResponse().setComplete();
    }

    private static final class PayloadTooLargeException extends RuntimeException {
    }
}
