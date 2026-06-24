package com.voisen.gatekeeper.filters;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IRouteConfigCache;
import com.voisen.gatekeeper.service.ITokenValidationService;
import com.voisen.gatekeeper.support.GatewayErrorResponseWriter;
import com.voisen.gatekeeper.util.ErrorCodeUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@ExtendWith(MockitoExtension.class)
class RouteAuthGatewayFilterFactoryTest {

    @Mock
    private IRouteConfigCache routeConfigCache;
    @Mock
    private ITokenValidationService tokenValidationService;
    @Mock
    private GatewayErrorResponseWriter errorResponseWriter;

    @Test
    void unauthorizedWithoutLoginUrlRendersErrorPage() {
        RouteAuthGatewayFilterFactory factory = new RouteAuthGatewayFilterFactory(
                routeConfigCache, tokenValidationService, errorResponseWriter);

        RouteRuntimeConfig config = RouteRuntimeConfig.builder()
                .routeId("test-route")
                .authEnabled(true)
                .build();

        when(routeConfigCache.getByRouteId("test-route")).thenReturn(config);
        when(tokenValidationService.validate(isNull(), eq(config))).thenReturn(Mono.just(false));
        when(routeConfigCache.resolveErrorPage("test-route", 401)).thenReturn(ErrorCodeUtils.DEFAULT_4XX_PAGE);
        when(errorResponseWriter.writeErrorResponse(any(), eq(401), eq(ErrorCodeUtils.DEFAULT_4XX_PAGE)))
                .thenReturn(Mono.empty());

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/protected").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        Route route = org.mockito.Mockito.mock(Route.class);
        when(route.getId()).thenReturn("test-route");
        exchange.getAttributes().put(GATEWAY_ROUTE_ATTR, route);

        factory.apply(new Object()).filter(exchange, chain -> Mono.empty()).block();

        verify(errorResponseWriter).writeErrorResponse(exchange, 401, ErrorCodeUtils.DEFAULT_4XX_PAGE);
    }

    @Test
    void bypassesAuthWhenClientIpMatchesWhitelist() {
        RouteAuthGatewayFilterFactory factory = new RouteAuthGatewayFilterFactory(
                routeConfigCache, tokenValidationService, errorResponseWriter);

        RouteRuntimeConfig config = RouteRuntimeConfig.builder()
                .routeId("test-route")
                .authEnabled(true)
                .authHostWhitelist(List.of("192.168.1.*"))
                .build();

        when(routeConfigCache.getByRouteId("test-route")).thenReturn(config);

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/protected")
                .header("Host", "gateway.example.com")
                .remoteAddress(new InetSocketAddress("192.168.1.88", 12345))
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        Route route = org.mockito.Mockito.mock(Route.class);
        when(route.getId()).thenReturn("test-route");
        exchange.getAttributes().put(GATEWAY_ROUTE_ATTR, route);

        factory.apply(new Object()).filter(exchange, chain -> Mono.empty()).block();

        verify(tokenValidationService, never()).validate(any(), eq(config));
    }
}
