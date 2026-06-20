package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.service.ITokenValidationService;
import com.voisen.gatekeeper.support.GatewayErrorResponseWriter;
import com.voisen.gatekeeper.util.AuthHostWhitelistUtils;
import com.voisen.gatekeeper.util.RouteAuthPathUtils;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@Component
public class RouteAuthGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

    private final IRouteConfigCache routeConfigCache;
    private final ITokenValidationService tokenValidationService;
    private final GatewayErrorResponseWriter errorResponseWriter;

    public RouteAuthGatewayFilterFactory(IRouteConfigCache routeConfigCache,
                                         ITokenValidationService tokenValidationService,
                                         GatewayErrorResponseWriter errorResponseWriter) {
        super(Object.class);
        this.routeConfigCache = routeConfigCache;
        this.tokenValidationService = tokenValidationService;
        this.errorResponseWriter = errorResponseWriter;
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
            if (route == null) {
                return chain.filter(exchange);
            }
            RouteRuntimeConfig runtimeConfig = routeConfigCache.getByRouteId(route.getId());
            if (runtimeConfig == null || !runtimeConfig.isAuthEnabled()) {
                return chain.filter(exchange);
            }

            String path = exchange.getRequest().getURI().getRawPath();
            if (RouteAuthPathUtils.isAuthExcluded(path, runtimeConfig.getAuthExcludePaths(), runtimeConfig.getLoginUrl())) {
                return chain.filter(exchange);
            }

            String host = AuthHostWhitelistUtils.resolveHost(exchange.getRequest());
            if (AuthHostWhitelistUtils.shouldBypassAuth(runtimeConfig.getAuthHostWhitelist(), host)) {
                return chain.filter(exchange);
            }

            String token = extractToken(exchange.getRequest(), runtimeConfig);
            return tokenValidationService.validate(token, runtimeConfig).flatMap(valid -> {
                if (valid) {
                    return chain.filter(exchange);
                }
                return redirectToLogin(exchange, runtimeConfig);
            });
        };
    }

    private String extractToken(ServerHttpRequest request, RouteRuntimeConfig config) {
        if (StringUtils.hasText(config.getTokenHeader())) {
            String headerValue = request.getHeaders().getFirst(config.getTokenHeader());
            if (StringUtils.hasText(headerValue)) {
                return stripBearer(headerValue);
            }
        }
        if (StringUtils.hasText(config.getTokenQueryParam())) {
            String queryToken = request.getQueryParams().getFirst(config.getTokenQueryParam());
            if (StringUtils.hasText(queryToken)) {
                return queryToken;
            }
        }
        if (StringUtils.hasText(config.getTokenCookie())) {
            HttpCookie cookie = request.getCookies().getFirst(config.getTokenCookie());
            if (cookie != null && StringUtils.hasText(cookie.getValue())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String stripBearer(String token) {
        if (token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return token;
    }

    private Mono<Void> redirectToLogin(ServerWebExchange exchange,
                                       RouteRuntimeConfig config) {
        if (!StringUtils.hasText(config.getLoginUrl())) {
            return writeUnauthorizedErrorPage(exchange);
        }
        String currentUrl = exchange.getRequest().getURI().toString();
        String param = config.getReturnUrlParam();
        String separator = config.getLoginUrl().contains("?") ? "&" : "?";
        String redirectUrl = config.getLoginUrl() + separator + param + "="
                + URLEncoder.encode(currentUrl, StandardCharsets.UTF_8);
        exchange.getResponse().setStatusCode(HttpStatus.FOUND);
        exchange.getResponse().getHeaders().setLocation(URI.create(redirectUrl));
        return exchange.getResponse().setComplete();
    }

    private Mono<Void> writeUnauthorizedErrorPage(ServerWebExchange exchange) {
        Route route = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
        String routeId = route == null ? null : route.getId();
        int statusCode = HttpStatus.UNAUTHORIZED.value();
        String errorPage = routeConfigCache.resolveErrorPage(routeId, statusCode);
        return errorResponseWriter.writeErrorResponse(exchange, statusCode, errorPage);
    }
}
