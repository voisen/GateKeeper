package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.TokenRevokeRequest;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.service.ITokenValidationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping(GatewayConstants.GATEWAY_AUTH_PATH_PREFIX)
@RequiredArgsConstructor
public class TokenRevokeController {

    private static final String REVOKE_TOKEN_HEADER = "X-Gateway-Revoke-Token";

    private final IRouteConfigCache routeConfigCache;
    private final ITokenValidationService tokenValidationService;

    @PostMapping("/token/revoke")
    public Mono<ApiResult<Void>> revoke(@Valid @RequestBody TokenRevokeRequest request,
                                        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                        @RequestHeader(value = REVOKE_TOKEN_HEADER, required = false) String revokeTokenHeader) {
        RouteRuntimeConfig config = routeConfigCache.getByRouteId(request.getRouteId());
        if (config == null || !config.isAuthEnabled()) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found or auth disabled"));
        }
        if (!StringUtils.hasText(config.getTokenRevokeAuthToken())) {
            return Mono.error(new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
                    "Route revoke auth token is not configured"));
        }
        String providedToken = resolveRevokeToken(authorization, revokeTokenHeader);
        if (!secureEquals(providedToken, config.getTokenRevokeAuthToken())) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid revoke auth token"));
        }
        return tokenValidationService.revoke(request.getRouteId(), request.getToken())
                .thenReturn(ApiResult.ok(null));
    }

    private String resolveRevokeToken(String authorization, String revokeTokenHeader) {
        if (StringUtils.hasText(revokeTokenHeader)) {
            return revokeTokenHeader.trim();
        }
        if (!StringUtils.hasText(authorization)) {
            return null;
        }
        if (authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        return authorization.trim();
    }

    private boolean secureEquals(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
