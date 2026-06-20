package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.config.GatewayAccessLogProperties;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.util.AccessLogContentTypeUtils;
import com.voisen.gatekeeper.util.SensitiveFieldMasker;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

/**
 * 网关转发 JSON / 表单请求的详细访问日志（跳过文件上传与下载）。
 */
@Component
@RequiredArgsConstructor
public class GatewayAccessLogGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger ACCESS_LOG = LogManager.getLogger("GATEWAY_ACCESS");

    private final GatewayAccessLogProperties properties;
    private final IRouteConfigCache routeConfigCache;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!properties.isEnabled()) {
            return chain.filter(exchange);
        }
        RouteRuntimeConfig routeConfig = resolveRouteConfig(exchange);
        if (routeConfig == null) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String requestContentType = request.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
        boolean logRequestBody = AccessLogContentTypeUtils.shouldLogRequestBody(requestContentType);

        if (!logRequestBody) {
            AtomicReference<String> responseBodyRef = new AtomicReference<>("");
            ServerHttpResponseDecorator responseDecorator = buildResponseDecorator(exchange, responseBodyRef);
            return chain.filter(exchange.mutate().response(responseDecorator).build())
                    .doOnSuccess(v -> writeSummary(exchange, routeConfig, null, responseBodyRef.get()));
        }

        return DataBufferUtils.join(request.getBody())
                .map(this::toBytes)
                .defaultIfEmpty(new byte[0])
                .flatMap(requestBytes -> {
                    String requestBody = requestBytes.length == 0 ? ""
                            : truncate(SensitiveFieldMasker.mask(new String(requestBytes, StandardCharsets.UTF_8)));

                    AtomicReference<String> responseBodyRef = new AtomicReference<>("");
                    ServerHttpRequestDecorator requestDecorator = new ServerHttpRequestDecorator(request) {
                        @Override
                        public Flux<DataBuffer> getBody() {
                            if (requestBytes.length == 0) {
                                return Flux.empty();
                            }
                            return Flux.defer(() -> Flux.just(exchange.getResponse().bufferFactory().wrap(requestBytes)));
                        }
                    };
                    ServerHttpResponseDecorator responseDecorator = buildResponseDecorator(exchange, responseBodyRef);

                    return chain.filter(exchange.mutate()
                                    .request(requestDecorator)
                                    .response(responseDecorator)
                                    .build())
                            .doOnSuccess(v -> writeSummary(exchange, routeConfig, requestBody, responseBodyRef.get()));
                });
    }

    private RouteRuntimeConfig resolveRouteConfig(ServerWebExchange exchange) {
        Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
        if (route == null) {
            return null;
        }
        return routeConfigCache.getByRouteId(route.getId());
    }

    private ServerHttpResponseDecorator buildResponseDecorator(ServerWebExchange exchange,
                                                               AtomicReference<String> responseBodyRef) {
        ServerHttpResponse response = exchange.getResponse();
        DataBufferFactory bufferFactory = response.bufferFactory();
        return new ServerHttpResponseDecorator(response) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                String responseContentType = getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
                String contentDisposition = getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
                String contentEncoding = getHeaders().getFirst(HttpHeaders.CONTENT_ENCODING);
                if (!AccessLogContentTypeUtils.shouldLogResponseBody(
                        responseContentType, contentDisposition, contentEncoding)) {
                    return super.writeWith(body);
                }
                if (body instanceof Flux<? extends DataBuffer> fluxBody) {
                    return super.writeWith(fluxBody.buffer().map(buffers -> {
                        DataBuffer joined = bufferFactory.join(buffers);
                        byte[] content = toBytes(joined);
                        DataBufferUtils.release(joined);
                        responseBodyRef.set(truncate(SensitiveFieldMasker.mask(
                                new String(content, StandardCharsets.UTF_8))));
                        return bufferFactory.wrap(content);
                    }));
                }
                return super.writeWith(body);
            }
        };
    }

    private void writeSummary(ServerWebExchange exchange, RouteRuntimeConfig routeConfig,
                              String requestBody, String responseBody) {
        ServerHttpRequest request = exchange.getRequest();
        int status = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value()
                : 0;
        ACCESS_LOG.info("route={} method={} path={} status={} reqBody={} respBody={}",
                routeConfig.getRouteId(),
                request.getMethod(),
                request.getURI().getRawPath(),
                status,
                StringUtils.hasText(requestBody) ? requestBody : "-",
                StringUtils.hasText(responseBody) ? responseBody : "-");
    }

    private byte[] toBytes(DataBuffer buffer) {
        byte[] bytes = new byte[buffer.readableByteCount()];
        buffer.read(bytes);
        DataBufferUtils.release(buffer);
        return bytes;
    }

    private String truncate(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        int max = Math.max(256, properties.getMaxBodyLength());
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max) + "...(truncated)";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 50;
    }
}
