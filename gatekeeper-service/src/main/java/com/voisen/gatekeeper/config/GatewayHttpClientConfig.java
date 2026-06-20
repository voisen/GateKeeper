package com.voisen.gatekeeper.config;

import com.voisen.gatekeeper.filter.SslAwareNettyRoutingFilter;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.IGatewayHttpClientHolder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.config.HttpClientProperties;
import org.springframework.cloud.gateway.filter.NettyRoutingFilter;
import org.springframework.cloud.gateway.filter.headers.HttpHeadersFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class GatewayHttpClientConfig {

    @Bean
    @Primary
    public NettyRoutingFilter sslAwareNettyRoutingFilter(IGatewayHttpClientHolder httpClientHolder,
                                                           ObjectProvider<List<HttpHeadersFilter>> headersFiltersProvider,
                                                           HttpClientProperties httpClientProperties) {
        return new SslAwareNettyRoutingFilter(httpClientHolder, headersFiltersProvider, httpClientProperties);
    }

    @Bean
    public WebClient.Builder webClientBuilder(IGatewayHttpClientHolder httpClientHolder) {
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClientForWebClient(httpClientHolder, false)));
    }

    public static HttpClient httpClientForWebClient(IGatewayHttpClientHolder holder, boolean ignoreSsl) {
        return ignoreSsl ? holder.getInsecureClient() : holder.getSecureClient();
    }

    public static WebClient buildRouteWebClient(IGatewayHttpClientHolder holder, RouteRuntimeConfig config) {
        boolean ignoreSsl = config != null && config.isIgnoreSslVerification();
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClientForWebClient(holder, ignoreSsl)))
                .build();
    }
}
