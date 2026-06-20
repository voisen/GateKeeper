package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.config.GatewayResponseCompressionProperties;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.ResponseCompressionUtils;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.List;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

/**
 * 按路由对 JSON / 文本响应启用 gzip 压缩（类似 nginx gzip on）。
 */
@Slf4j
@Component
public class ResponseCompressionGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;
    private final GatewayResponseCompressionProperties properties;

    public ResponseCompressionGatewayFilterFactory(IRouteConfigCache routeConfigCache,
                                                     GatewayResponseCompressionProperties properties) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
        this.properties = properties;
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
            if (route == null) {
                return chain.filter(exchange);
            }
            RouteRuntimeConfig runtimeConfig = routeConfigCache.getByRouteId(route.getId());
            if (runtimeConfig == null || !runtimeConfig.isResponseCompressionEnabled()) {
                return chain.filter(exchange);
            }
            if (!ResponseCompressionUtils.acceptsGzip(
                    exchange.getRequest().getHeaders().getFirst(HttpHeaders.ACCEPT_ENCODING))) {
                return chain.filter(exchange);
            }
            if (ResponseCompressionUtils.hasRangeRequest(
                    exchange.getRequest().getHeaders().getFirst(HttpHeaders.RANGE))) {
                return chain.filter(exchange);
            }

            List<String> allowedContentTypes = resolveContentTypes(runtimeConfig);
            ServerHttpResponseDecorator decorated = buildCompressionDecorator(
                    exchange.getResponse(), resolveMinBytes(runtimeConfig), allowedContentTypes);
            return chain.filter(exchange.mutate().response(decorated).build());
        };
    }

    private List<String> resolveContentTypes(RouteRuntimeConfig runtimeConfig) {
        List<String> routeTypes = runtimeConfig.getResponseCompressionContentTypes();
        if (routeTypes != null && !routeTypes.isEmpty()) {
            return routeTypes;
        }
        return properties.getContentTypes();
    }

    private int resolveMinBytes(RouteRuntimeConfig runtimeConfig) {
        if (runtimeConfig.getResponseCompressionMinBytes() != null
                && runtimeConfig.getResponseCompressionMinBytes() > 0) {
            return runtimeConfig.getResponseCompressionMinBytes();
        }
        return properties.getMinBytes();
    }

    private ServerHttpResponseDecorator buildCompressionDecorator(ServerHttpResponse response,
                                                                  int minBytes,
                                                                  List<String> allowedContentTypes) {
        DataBufferFactory bufferFactory = response.bufferFactory();
        return new ServerHttpResponseDecorator(response) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                return compressBody(body, bufferFactory, minBytes, allowedContentTypes);
            }

            @Override
            public Mono<Void> writeAndFlushWith(Publisher<? extends Publisher<? extends DataBuffer>> body) {
                return Flux.from(body)
                        .concatMap(inner -> DataBufferUtils.join(Flux.from(inner)))
                        .collectList()
                        .flatMap(buffers -> {
                            if (buffers.isEmpty()) {
                                return super.writeWith(Flux.empty());
                            }
                            DataBuffer joined = bufferFactory.join(buffers);
                            return compressBody(Mono.just(joined), bufferFactory, minBytes, allowedContentTypes);
                        });
            }

            private Mono<Void> compressBody(Publisher<? extends DataBuffer> body,
                                            DataBufferFactory bufferFactory,
                                            int minBytes,
                                            List<String> allowedContentTypes) {
                if (getHeaders().getFirst(HttpHeaders.CONTENT_ENCODING) != null) {
                    return super.writeWith(body);
                }
                String contentType = getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
                String contentDisposition = getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
                if (!ResponseCompressionUtils.shouldCompressResponse(
                        contentType, contentDisposition, allowedContentTypes)) {
                    return super.writeWith(body);
                }
                return DataBufferUtils.join(Flux.from(body))
                        .flatMap(joined -> {
                            byte[] raw = toBytes(joined);
                            if (raw.length < minBytes) {
                                return super.writeWith(Mono.just(bufferFactory.wrap(raw)));
                            }
                            try {
                                byte[] compressed = ResponseCompressionUtils.gzip(raw);
                                if (compressed.length >= raw.length) {
                                    return super.writeWith(Mono.just(bufferFactory.wrap(raw)));
                                }
                                getHeaders().set(HttpHeaders.CONTENT_ENCODING, "gzip");
                                getHeaders().setContentLength(compressed.length);
                                getHeaders().remove(HttpHeaders.TRANSFER_ENCODING);
                                ResponseCompressionUtils.appendVaryAcceptEncoding(getHeaders());
                                return super.writeWith(Mono.just(bufferFactory.wrap(compressed)));
                            } catch (IOException e) {
                                log.warn("Failed to gzip response body: {}", e.getMessage());
                                return super.writeWith(Mono.just(bufferFactory.wrap(raw)));
                            }
                        });
            }
        };
    }

    private byte[] toBytes(DataBuffer buffer) {
        byte[] bytes = new byte[buffer.readableByteCount()];
        buffer.read(bytes);
        DataBufferUtils.release(buffer);
        return bytes;
    }
}
