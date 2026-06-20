package com.voisen.gatekeeper.service.auth;

import com.voisen.gatekeeper.model.TokenValidationResult;
import reactor.core.publisher.Mono;

public interface ITokenValidationCache {

    TokenValidationResult getLocal(String cacheKey);

    Mono<TokenValidationResult> get(String cacheKey);

    void putLocal(String cacheKey, TokenValidationResult result);

    Mono<Void> put(String cacheKey, TokenValidationResult result);

    Mono<Void> evict(String cacheKey);

    boolean isRedisEnabled();
}
