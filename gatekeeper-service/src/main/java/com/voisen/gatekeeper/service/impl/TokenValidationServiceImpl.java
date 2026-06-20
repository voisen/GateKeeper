package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.ITokenValidationService;
import com.voisen.gatekeeper.service.auth.TokenValidationCoordinator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class TokenValidationServiceImpl implements ITokenValidationService {

    private final TokenValidationCoordinator tokenValidationCoordinator;

    @Override
    public Mono<Boolean> validate(String token, RouteRuntimeConfig config) {
        return tokenValidationCoordinator.validate(token, config);
    }

    @Override
    public Mono<Void> revoke(String routeId, String token) {
        return tokenValidationCoordinator.revoke(routeId, token);
    }
}
