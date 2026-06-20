package com.voisen.gatekeeper.filter;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IGatewayHttpClientHolder;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.cloud.gateway.config.HttpClientProperties;
import org.springframework.cloud.gateway.filter.NettyRoutingFilter;
import org.springframework.cloud.gateway.filter.headers.HttpHeadersFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ServerWebExchange;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.springframework.cloud.gateway.support.RouteMetadataUtils.CONNECT_TIMEOUT_ATTR;
import static org.springframework.cloud.gateway.support.RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR;

public class SslAwareNettyRoutingFilter extends NettyRoutingFilter {

    private final IGatewayHttpClientHolder httpClientHolder;
    private final HttpClientProperties httpClientProperties;

    public SslAwareNettyRoutingFilter(IGatewayHttpClientHolder httpClientHolder,
                                      ObjectProvider<List<HttpHeadersFilter>> headersFiltersProvider,
                                      HttpClientProperties httpClientProperties) {
        super(httpClientHolder.getSecureClient(), headersFiltersProvider, httpClientProperties);
        this.httpClientHolder = httpClientHolder;
        this.httpClientProperties = httpClientProperties;
    }

    @Override
    protected HttpClient getHttpClient(Route route, ServerWebExchange exchange) {
        HttpClient client = shouldIgnoreSsl(exchange)
                ? httpClientHolder.getInsecureClient()
                : httpClientHolder.getSecureClient();

        Object connectTimeoutAttr = route.getMetadata().get(CONNECT_TIMEOUT_ATTR) != null
                ? route.getMetadata().get(CONNECT_TIMEOUT_ATTR)
                : httpClientProperties.getConnectTimeout();
        Integer connectTimeout = parseInteger(connectTimeoutAttr);
        if (connectTimeout != null && connectTimeout > 0) {
            client = client.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeout);
        }

        Object responseTimeoutAttr = route.getMetadata().get(RESPONSE_TIMEOUT_ATTR) != null
                ? route.getMetadata().get(RESPONSE_TIMEOUT_ATTR)
                : httpClientProperties.getResponseTimeout();
        Duration responseTimeout = parseDuration(responseTimeoutAttr);
        if (responseTimeout != null && !responseTimeout.isZero() && !responseTimeout.isNegative()) {
            client = client.responseTimeout(responseTimeout);
        }

        Integer sendTimeoutMs = parseInteger(route.getMetadata().get(GatewayConstants.SEND_TIMEOUT_ATTR));
        if (sendTimeoutMs != null && sendTimeoutMs > 0) {
            long seconds = Math.max(1, (sendTimeoutMs + 999L) / 1000L);
            client = client.doOnConnected(conn ->
                    conn.addHandlerLast(new WriteTimeoutHandler(seconds, TimeUnit.SECONDS)));
        }

        return client;
    }

    private static Integer parseInteger(Object value) {
        if (value instanceof Integer integer) {
            return integer;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null && !value.toString().isBlank()) {
            return Integer.parseInt(value.toString());
        }
        return null;
    }

    private static Duration parseDuration(Object value) {
        if (value instanceof Duration duration) {
            return duration;
        }
        if (value instanceof Number number) {
            return Duration.ofMillis(number.longValue());
        }
        if (value != null && !value.toString().isBlank()) {
            String text = value.toString().trim();
            try {
                return Duration.parse(text);
            } catch (Exception ignored) {
                return Duration.ofMillis(Long.parseLong(text));
            }
        }
        return null;
    }

    private boolean shouldIgnoreSsl(ServerWebExchange exchange) {
        RouteRuntimeConfig config = exchange.getAttribute(GatewayConstants.ROUTE_CONFIG_ATTR);
        return config != null && config.isIgnoreSslVerification();
    }
}
