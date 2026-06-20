package com.voisen.gatekeeper.handler;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.exception.LoginRateLimitedException;
import com.voisen.gatekeeper.exception.UnauthorizedException;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.service.IGatewayErrorPageRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;

/**
 * 全局异常处理器：管理端返回 JSON，网关错误页场景返回服务端渲染 HTML。
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GatewayExceptionHandler {

    private final IGatewayErrorPageRenderer errorPageRenderer;

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResult<Void>> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResult.fail(401, ex.getMessage()));
    }

    @ExceptionHandler(LoginRateLimitedException.class)
    public ResponseEntity<ApiResult<Void>> handleLoginRateLimited(LoginRateLimitedException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(ex.getRetryAfterSeconds()))
                .body(ApiResult.fail(429, ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResult<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResult.fail(400, ex.getMessage()));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiResult<Void>> handleValidationError(WebExchangeBindException ex) {
        String message = ex.getBindingResult().getAllErrors().stream()
                .findFirst()
                .map(err -> err.getDefaultMessage())
                .orElse("请求参数校验失败");
        return ResponseEntity.badRequest().body(ApiResult.fail(400, message));
    }

    @ExceptionHandler(Exception.class)
    public Object handleException(Exception ex, ServerWebExchange exchange) {
        if (isAdminRequest(exchange)) {
            return handleAdminException(ex);
        }
        return handleGatewayHtmlException(ex, exchange);
    }

    private ResponseEntity<ApiResult<Void>> handleAdminException(Exception ex) {
        if (ex instanceof IllegalArgumentException illegalArgumentException) {
            return handleIllegalArgument(illegalArgumentException);
        }
        if (ex instanceof UnauthorizedException unauthorizedException) {
            return handleUnauthorized(unauthorizedException);
        }
        if (ex instanceof LoginRateLimitedException rateLimitedException) {
            return handleLoginRateLimited(rateLimitedException);
        }
        log.error("Admin API unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResult.fail(500, "服务内部错误"));
    }

    private ResponseEntity<byte[]> handleGatewayHtmlException(Exception ex, ServerWebExchange exchange) {
        int statusCode = resolveStatusCode(ex);
        String requestPath = exchange.getRequest().getURI().getPath();
        byte[] html = errorPageRenderer.render(statusCode, requestPath);
        log.debug("Gateway HTML error response: status={}, path={}", statusCode, requestPath);
        return ResponseEntity.status(statusCode)
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    private boolean isAdminRequest(ServerWebExchange exchange) {
        String path = exchange.getRequest().getURI().getPath();
        return path.startsWith(GatewayConstants.ADMIN_PATH_PREFIX);
    }

    private int resolveStatusCode(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            return errorResponse.getStatusCode().value();
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }
}
