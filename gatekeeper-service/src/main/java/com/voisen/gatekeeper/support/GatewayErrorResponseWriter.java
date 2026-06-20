package com.voisen.gatekeeper.support;

import com.voisen.gatekeeper.service.IGatewayErrorPageRenderer;
import com.voisen.gatekeeper.util.ErrorCodeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * 统一的网关错误响应写入器。
 */
@Component
@RequiredArgsConstructor
public class GatewayErrorResponseWriter {

    private final IGatewayErrorPageRenderer errorPageRenderer;

    public Mono<Void> writeErrorResponse(ServerWebExchange exchange, int statusCode, String configuredPageUrl) {
        String requestPath = exchange.getRequest().getURI().getPath();
        if (ErrorCodeUtils.shouldRenderInternally(configuredPageUrl)) {
            return writeHtml(exchange, statusCode, requestPath);
        }
        return redirect(exchange, configuredPageUrl.trim());
    }

    public Mono<Void> writeHtml(ServerWebExchange exchange, int statusCode, String requestPath) {
        byte[] html = errorPageRenderer.render(statusCode, requestPath);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.valueOf(statusCode));
        response.getHeaders().setContentType(MediaType.TEXT_HTML);
        DataBuffer buffer = response.bufferFactory().wrap(html);
        return response.writeWith(Mono.just(buffer));
    }

    private Mono<Void> redirect(ServerWebExchange exchange, String targetUrl) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.FOUND);
        response.getHeaders().setLocation(URI.create(targetUrl));
        return response.setComplete();
    }
}
