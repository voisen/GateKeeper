package com.voisen.gatekeeper.filter;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.util.ClientIpUtils;
import com.voisen.gatekeeper.util.SensitiveFieldMasker;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 管理端关键操作审计日志。
 */
@Component
@RequiredArgsConstructor
public class AdminAuditWebFilter implements WebFilter, Ordered {

    private static final Logger AUDIT_LOG = LogManager.getLogger("GATEWAY_ADMIN_AUDIT");

    private static final Set<String> SKIP_PATHS = Set.of(
            GatewayConstants.ADMIN_PATH_PREFIX + "/system/status",
            GatewayConstants.ADMIN_PATH_PREFIX + "/system/status/stream",
            GatewayConstants.ADMIN_PATH_PREFIX + "/logs/stream",
            GatewayConstants.ADMIN_PATH_PREFIX + "/auth/login"
    );

    private final IAdminAuthService adminAuthService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (!path.startsWith(GatewayConstants.ADMIN_PATH_PREFIX)) {
            return chain.filter(exchange);
        }
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        if (SKIP_PATHS.contains(normalize(path))) {
            return chain.filter(exchange);
        }
        if (!shouldAudit(exchange.getRequest())) {
            return chain.filter(exchange);
        }

        String clientIp = ClientIpUtils.resolve(exchange.getRequest());
        String token = adminAuthService.extractToken(exchange.getRequest());
        IAdminAuthService.AdminSession session = adminAuthService.getSession(token, clientIp);
        String username = session != null ? session.username() : "-";
        DataBufferFactory bufferFactory = exchange.getResponse().bufferFactory();

        return readRequestBody(exchange.getRequest())
                .flatMap(body -> {
                    ServerHttpRequestDecorator decorator = bodyDecorator(exchange.getRequest(), body, bufferFactory);
                    return chain.filter(exchange.mutate().request(decorator).build())
                            .doOnSuccess(v -> writeAudit(exchange, username, clientIp, body));
                });
    }

    private boolean shouldAudit(ServerHttpRequest request) {
        HttpMethod method = request.getMethod();
        if (method == null) {
            return false;
        }
        if (HttpMethod.POST.equals(method) || HttpMethod.PUT.equals(method)
                || HttpMethod.PATCH.equals(method) || HttpMethod.DELETE.equals(method)) {
            return true;
        }
        String path = request.getURI().getPath();
        return HttpMethod.GET.equals(method) && path.contains("/routes/");
    }

    private Mono<byte[]> readRequestBody(ServerHttpRequest request) {
        return DataBufferUtils.join(request.getBody())
                .map(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);
                    return bytes;
                })
                .defaultIfEmpty(new byte[0]);
    }

    private ServerHttpRequestDecorator bodyDecorator(ServerHttpRequest request, byte[] body,
                                                     DataBufferFactory bufferFactory) {
        return new ServerHttpRequestDecorator(request) {
            @Override
            public Flux<DataBuffer> getBody() {
                if (body.length == 0) {
                    return Flux.empty();
                }
                return Flux.defer(() -> Flux.just(bufferFactory.wrap(body)));
            }
        };
    }

    private void writeAudit(ServerWebExchange exchange, String username, String clientIp, byte[] body) {
        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();
        int status = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value()
                : 0;
        String payload = body.length == 0 ? ""
                : SensitiveFieldMasker.mask(new String(body, StandardCharsets.UTF_8));
        if (payload.length() > 4096) {
            payload = payload.substring(0, 4096) + "...(truncated)";
        }
        AUDIT_LOG.info("admin action user={} ip={} method={} path={} status={} body={}",
                username, clientIp, method, path, status, payload);
    }

    private String normalize(String path) {
        if (path.length() > 1 && path.endsWith("/")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 15;
    }
}
