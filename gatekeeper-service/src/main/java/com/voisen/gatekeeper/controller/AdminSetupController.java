package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.LoginResponse;
import com.voisen.gatekeeper.dto.SetupRequest;
import com.voisen.gatekeeper.dto.SetupStatusResponse;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.service.IAdminUserService;
import com.voisen.gatekeeper.util.ClientIpUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * 管理后台首次初始化接口，用于创建初始管理员并完成自动登录。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/setup")
@RequiredArgsConstructor
public class AdminSetupController {

    private final IAdminUserService adminUserService;
    private final IAdminAuthService adminAuthService;

    /**
     * 查询是否仍需执行首次初始化。
     */
    @GetMapping("/status")
    public ApiResult<SetupStatusResponse> status() {
        return ApiResult.ok(SetupStatusResponse.builder()
                .setupRequired(adminUserService.isSetupRequired())
                .build());
    }

    /**
     * 执行首次初始化，创建初始管理员并自动登录。
     */
    @PostMapping
    public Mono<ApiResult<LoginResponse>> setup(@Valid @RequestBody SetupRequest request,
                                                ServerWebExchange exchange) {
        String clientIp = ClientIpUtils.resolve(exchange.getRequest());
        IAdminAuthService.LoginResult result = adminAuthService.setupAndLogin(request, clientIp);
        exchange.getResponse().addCookie(buildSessionCookie(
                result.token(), result.response().getExpireInSeconds(), exchange));
        return Mono.just(ApiResult.ok(result.response()));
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
