package com.voisen.gatekeeper.service.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.voisen.gatekeeper.config.GatewayAuthCacheProperties;
import com.voisen.gatekeeper.model.TokenValidationResult;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class TokenValidationCacheImpl implements ITokenValidationCache {

    private static final String REDIS_VALUE = "1";

    private final Cache<String, TokenValidationResult> localCache;
    private final ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider;
    private final GatewayAuthCacheProperties properties;

    public TokenValidationCacheImpl(GatewayAuthCacheProperties properties,
                                    ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider) {
        this.properties = properties;
        this.redisTemplateProvider = redisTemplateProvider;
        this.localCache = Caffeine.newBuilder()
                .maximumSize(properties.getLocalMaxSize())
                .expireAfter(new TokenValidationCacheExpiry(properties))
                .build();
    }

    @Override
    public TokenValidationResult getLocal(String cacheKey) {
        TokenValidationResult cached = localCache.getIfPresent(cacheKey);
        if (cached == null || cached.isExpired()) {
            if (cached != null) {
                localCache.invalidate(cacheKey);
            }
            return null;
        }
        return cached;
    }

    @Override
    public Mono<TokenValidationResult> get(String cacheKey) {
        TokenValidationResult local = getLocal(cacheKey);
        if (local != null) {
            return Mono.just(local);
        }
        if (!isRedisEnabled()) {
            return Mono.empty();
        }
        ReactiveStringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return Mono.empty();
        }
        return redis.opsForValue().get(cacheKey)
                .flatMap(value -> {
                    if (!REDIS_VALUE.equals(value)) {
                        return Mono.empty();
                    }
                    return redis.getExpire(cacheKey)
                            .map(expire -> {
                                if (expire == null || expire.isNegative() || expire.isZero()) {
                                    return null;
                                }
                                long ttlSeconds = Math.max(1, expire.getSeconds());
                                return TokenValidationResult.of(true, ttlSeconds);
                            });
                })
                .doOnNext(result -> {
                    if (result != null && result.cacheable()) {
                        putLocal(cacheKey, result);
                    }
                })
                .filter(result -> result != null && result.cacheable());
    }

    @Override
    public void putLocal(String cacheKey, TokenValidationResult result) {
        if (result == null || !result.cacheable()) {
            return;
        }
        localCache.put(cacheKey, result);
    }

    @Override
    public Mono<Void> put(String cacheKey, TokenValidationResult result) {
        if (result == null || !result.cacheable()) {
            return Mono.empty();
        }
        putLocal(cacheKey, result);
        if (!isRedisEnabled()) {
            return Mono.empty();
        }
        ReactiveStringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return Mono.empty();
        }
        Duration ttl = Duration.ofSeconds(result.ttlSeconds());
        return redis.opsForValue().set(cacheKey, REDIS_VALUE, ttl).then();
    }

    @Override
    public Mono<Void> evict(String cacheKey) {
        localCache.invalidate(cacheKey);
        if (!isRedisEnabled()) {
            return Mono.empty();
        }
        ReactiveStringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return Mono.empty();
        }
        return redis.delete(cacheKey).then();
    }

    @Override
    public boolean isRedisEnabled() {
        return properties.isRedisEnabled();
    }
}
