package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.ChangePasswordRequest;
import com.voisen.gatekeeper.dto.LoginRequest;
import com.voisen.gatekeeper.dto.LoginResponse;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.util.ClientIpUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * 管理后台认证接口，提供登录、登出、当前用户查询与改密能力。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private static final Logger AUDIT_LOG = LogManager.getLogger("GATEWAY_ADMIN_AUDIT");

    private final IAdminAuthService adminAuthService;

    /**
     * 管理员登录，成功后写入 HttpOnly 会话 Cookie。
     */
    @PostMapping("/login")
    public Mono<ApiResult<LoginResponse>> login(@Valid @RequestBody LoginRequest request,
                                                ServerWebExchange exchange) {
        String clientIp = ClientIpUtils.resolve(exchange.getRequest());
        try {
            IAdminAuthService.LoginResult result = adminAuthService.login(request, clientIp);
            exchange.getResponse().addCookie(buildSessionCookie(
                    result.token(), result.response().getExpireInSeconds(), exchange));
            AUDIT_LOG.info("login success ip={} username={}", clientIp, request.getUsername());
            return Mono.just(ApiResult.ok(result.response()));
        } catch (RuntimeException ex) {
            throw ex;
        }
    }

    /**
     * 管理员登出，清除服务端会话与 Cookie。
     */
    @PostMapping("/logout")
    public Mono<ApiResult<Void>> logout(ServerWebExchange exchange) {
        String token = adminAuthService.extractToken(exchange.getRequest());
        adminAuthService.logout(token);
        exchange.getResponse().addCookie(clearSessionCookie(exchange));
        return Mono.just(ApiResult.ok(null));
    }

    /**
     * 获取当前登录用户信息。
     */
    @GetMapping("/me")
    public Mono<ApiResult<AdminUserResponse>> me(ServerWebExchange exchange) {
        String token = adminAuthService.extractToken(exchange.getRequest());
        return Mono.just(ApiResult.ok(adminAuthService.currentUser(token)));
    }

    /**
     * 修改当前用户密码，成功后清除会话 Cookie 要求重新登录。
     */
    @PostMapping("/change-password")
    public Mono<ApiResult<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                ServerWebExchange exchange) {
        String token = adminAuthService.extractToken(exchange.getRequest());
        adminAuthService.changePassword(token, request);
        exchange.getResponse().addCookie(clearSessionCookie(exchange));
        return Mono.just(ApiResult.ok(null));
    }

    private ResponseCookie buildSessionCookie(String token, long expireSeconds, ServerWebExchange exchange) {
        return ResponseCookie.from(GatewayConstants.ADMIN_TOKEN_COOKIE, token)
                .path(GatewayConstants.ADMIN_PATH_PREFIX)
                .httpOnly(true)
                .secure(isHttpsRequest(exchange))
                .sameSite("Strict")
                .maxAge(Duration.ofSeconds(expireSeconds))
                .build();
    }

    private ResponseCookie clearSessionCookie(ServerWebExchange exchange) {
        return ResponseCookie.from(GatewayConstants.ADMIN_TOKEN_COOKIE, "")
                .path(GatewayConstants.ADMIN_PATH_PREFIX)
                .secure(isHttpsRequest(exchange))
                .sameSite("Strict")
                .maxAge(0)
                .build();
    }

    private static boolean isHttpsRequest(ServerWebExchange exchange) {
        String scheme = exchange.getRequest().getURI().getScheme();
        if ("https".equalsIgnoreCase(scheme)) {
            return true;
        }
        String forwardedProto = exchange.getRequest().getHeaders()
                .getFirst("X-Forwarded-Proto");
        return "https".equalsIgnoreCase(forwardedProto);
    }
}
