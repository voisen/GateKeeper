package com.voisen.gatekeeper.filter;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.service.IAdminUserService;
import com.voisen.gatekeeper.util.AdminStaticResourceUtils;
import com.voisen.gatekeeper.util.ClientIpUtils;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class AdminAuthWebFilter implements WebFilter, Ordered {

    private static final Set<String> SETUP_PUBLIC_PATHS = Set.of(
            GatewayConstants.ADMIN_PATH_PREFIX + "/setup",
            GatewayConstants.ADMIN_PATH_PREFIX + "/setup/status"
    );

    private static final Set<String> LOGIN_PUBLIC_PATHS = Set.of(
            GatewayConstants.ADMIN_PATH_PREFIX + "/setup/status",
            GatewayConstants.ADMIN_PATH_PREFIX + "/auth/login"
    );

    private final IAdminAuthService adminAuthService;
    private final IAdminUserService adminUserService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = normalizePath(exchange.getRequest().getURI().getPath());
        if (!path.startsWith(GatewayConstants.ADMIN_PATH_PREFIX)) {
            return chain.filter(exchange);
        }

        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }

        if (AdminStaticResourceUtils.isStaticResource(path)) {
            return chain.filter(exchange);
        }

        if (adminUserService.isSetupRequired()) {
            if (isSetupPublicPath(path)) {
                return chain.filter(exchange);
            }
            return writeJson(exchange.getResponse(), HttpStatus.PRECONDITION_REQUIRED,
                    ApiResult.fail(428, "Initial setup required"));
        }

        if (isLoginPublicPath(path)) {
            return chain.filter(exchange);
        }

        String token = adminAuthService.extractToken(exchange.getRequest());
        String clientIp = ClientIpUtils.resolve(exchange.getRequest());
        if (adminAuthService.getSession(token, clientIp) == null) {
            return writeJson(exchange.getResponse(), HttpStatus.UNAUTHORIZED,
                    ApiResult.fail(401, "Login required"));
        }
        return chain.filter(exchange);
    }

    private String normalizePath(String path) {
        if (path.length() > 1 && path.endsWith("/")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }

    private boolean isSetupPublicPath(String path) {
        return SETUP_PUBLIC_PATHS.contains(path);
    }

    private boolean isLoginPublicPath(String path) {
        return LOGIN_PUBLIC_PATHS.contains(path);
    }

    private Mono<Void> writeJson(ServerHttpResponse response, HttpStatus status, ApiResult<?> body) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = JSONUtil.toJsonStr(body);
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes());
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
