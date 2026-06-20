package com.voisen.gatekeeper.service.auth;

import com.voisen.gatekeeper.config.GatewayAuthCacheProperties;
import com.voisen.gatekeeper.config.GatewayHttpClientConfig;
import com.voisen.gatekeeper.enums.AuthType;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.model.TokenValidationResult;
import com.voisen.gatekeeper.service.IGatewayHttpClientHolder;
import com.voisen.gatekeeper.util.UpstreamAuthResponseParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class UpstreamTokenValidator {

    private final IGatewayHttpClientHolder httpClientHolder;
    private final GatewayAuthCacheProperties cacheProperties;

    public Mono<TokenValidationResult> validate(String token, RouteRuntimeConfig config) {
        if (config.getAuthType() == AuthType.RPC) {
            return validateRpc(token, config);
        }
        return validateHttp(token, config);
    }

    private Mono<TokenValidationResult> validateHttp(String token, RouteRuntimeConfig config) {
        if (!StringUtils.hasText(config.getUpstreamAuthUrl())) {
            log.warn("Route {} auth enabled but upstreamAuthUrl is empty", config.getRouteId());
            return Mono.just(TokenValidationResult.invalid());
        }
        WebClient client = GatewayHttpClientConfig.buildRouteWebClient(httpClientHolder, config);
        return client.get()
                .uri(config.getUpstreamAuthUrl())
                .header(HttpHeaders.AUTHORIZATION, normalizeBearer(token))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .bodyToMono(Map.class)
                .map(body -> UpstreamAuthResponseParser.parse(body, cacheProperties))
                .timeout(cacheProperties.getUpstreamTimeout())
                .onErrorResume(ex -> {
                    log.warn("HTTP auth validation failed for route {}: {}", config.getRouteId(), ex.getMessage());
                    return Mono.just(TokenValidationResult.invalid());
                });
    }

    @SuppressWarnings("unchecked")
    private Mono<TokenValidationResult> validateRpc(String token, RouteRuntimeConfig config) {
        if (!StringUtils.hasText(config.getUpstreamRpcAuthService())) {
            log.warn("Route {} RPC auth enabled but upstreamRpcAuthService is empty", config.getRouteId());
            return Mono.just(TokenValidationResult.invalid());
        }
        Map<String, Object> body = new HashMap<>();
        body.put("service", config.getUpstreamRpcAuthService());
        body.put("method", "validateToken");
        body.put("token", token);

        WebClient client = GatewayHttpClientConfig.buildRouteWebClient(httpClientHolder, config);
        return client.post()
                .uri(URI.create(config.getUpstreamRpcAuthService()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .map(result -> UpstreamAuthResponseParser.parse(result, cacheProperties))
                .timeout(cacheProperties.getUpstreamTimeout())
                .onErrorResume(ex -> {
                    log.warn("RPC auth validation failed for route {}: {}", config.getRouteId(), ex.getMessage());
                    return Mono.just(TokenValidationResult.invalid());
                });
    }

    private String normalizeBearer(String token) {
        if (token.startsWith("Bearer ")) {
            return token;
        }
        return "Bearer " + token;
    }
}
