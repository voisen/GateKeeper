package com.voisen.gatekeeper.service.auth;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.model.TokenValidationResult;
import com.voisen.gatekeeper.util.TokenCacheKeyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class TokenValidationCoordinator {

    private final ITokenValidationCache tokenValidationCache;
    private final UpstreamTokenValidator upstreamTokenValidator;
    private final ConcurrentHashMap<String, Mono<TokenValidationResult>> inflightValidations = new ConcurrentHashMap<>();

    public Mono<Boolean> validate(String token, RouteRuntimeConfig config) {
        if (!StringUtils.hasText(token)) {
            return Mono.just(false);
        }
        String cacheKey = TokenCacheKeyUtils.build(config.getRouteId(), token);

        TokenValidationResult local = tokenValidationCache.getLocal(cacheKey);
        if (local != null && local.cacheable()) {
            return Mono.just(local.valid());
        }

        return tokenValidationCache.get(cacheKey)
                .flatMap(cached -> Mono.just(cached.valid()))
                .switchIfEmpty(validateWithDedup(token, config, cacheKey));
    }

    public Mono<Void> revoke(String routeId, String token) {
        if (!StringUtils.hasText(routeId) || !StringUtils.hasText(token)) {
            return Mono.empty();
        }
        String cacheKey = TokenCacheKeyUtils.build(routeId, token);
        inflightValidations.remove(cacheKey);
        return tokenValidationCache.evict(cacheKey);
    }

    private Mono<Boolean> validateWithDedup(String token, RouteRuntimeConfig config, String cacheKey) {
        Mono<TokenValidationResult> shared = inflightValidations.computeIfAbsent(cacheKey, key ->
                upstreamTokenValidator.validate(token, config)
                        .flatMap(result -> tokenValidationCache.put(key, result).thenReturn(result))
                        .cache()
                        .doFinally(signal -> inflightValidations.remove(key))
        );
        return shared.map(TokenValidationResult::valid);
    }
}
