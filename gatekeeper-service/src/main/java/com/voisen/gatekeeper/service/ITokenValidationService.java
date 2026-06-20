package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import reactor.core.publisher.Mono;

/**
 * Token 校验服务接口，支持 HTTP 与 RPC 两种上游认证方式。
 */
public interface ITokenValidationService {

    /**
     * 校验 token 是否有效，根据路由配置的认证类型选择 HTTP 或 RPC 校验。
     */
    Mono<Boolean> validate(String token, RouteRuntimeConfig config);

    /**
     * 撤销指定路由下 token 的缓存。
     */
    Mono<Void> revoke(String routeId, String token);
}
