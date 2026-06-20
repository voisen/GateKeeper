package com.voisen.gatekeeper.handler;

import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.support.GatewayErrorResponseWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-1)
@RequiredArgsConstructor
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final IRouteConfigCache routeConfigCache;
    private final GatewayErrorResponseWriter errorResponseWriter;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        int statusCode = resolveStatusCode(ex);
        String errorPage = routeConfigCache.resolveErrorPage(null, statusCode);
        if (StringUtils.hasText(errorPage)) {
            return errorResponseWriter.writeErrorResponse(exchange, statusCode, errorPage);
        }
        if (statusCode >= 400) {
            return errorResponseWriter.writeHtml(exchange, statusCode, exchange.getRequest().getURI().getPath());
        }

        exchange.getResponse().setStatusCode(HttpStatus.valueOf(statusCode));
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + statusCode + ",\"message\":\"" + safeMessage(ex) + "\"}";
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes());
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private int resolveStatusCode(Throwable ex) {
        if (ex instanceof NotFoundException) {
            return HttpStatus.NOT_FOUND.value();
        }
        if (ex instanceof ResponseStatusException responseStatusException) {
            return responseStatusException.getStatusCode().value();
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private String safeMessage(Throwable ex) {
        String message = ex.getMessage();
        if (message == null) {
            return "Gateway error";
        }
        return message.replace("\"", "\\\"");
    }
}
