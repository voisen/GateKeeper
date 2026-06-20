package com.voisen.gatekeeper.config;

import com.voisen.gatekeeper.constant.GatewayConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.config.ResourceHandlerRegistry;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.net.URI;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;


@Configuration(proxyBeanMethods = false)
public class AdminWebConfig implements WebFluxConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(GatewayConstants.ADMIN_PATH_PREFIX + "/**")
                .addResourceLocations("classpath:/static/");
    }


    @Bean
    public RouterFunction<ServerResponse> welcomeRouter() {
        ClassPathResource adminIndexResource = new ClassPathResource("static/index.html");
        ClassPathResource defaultPageResource = new ClassPathResource("templates/welcome/index.html");
        return route()
                .GET("/", req ->
                        ServerResponse.ok()
                                .contentType(MediaType.TEXT_HTML)
                                .body(BodyInserters.fromResource(defaultPageResource))
                )
                .GET(GatewayConstants.ADMIN_PATH_PREFIX, req ->
                        ServerResponse.temporaryRedirect(
                                URI.create(GatewayConstants.ADMIN_PATH_PREFIX + "/")).build()
                )
                .GET(GatewayConstants.ADMIN_PATH_PREFIX + "/", req ->
                        ServerResponse.ok()
                                .contentType(MediaType.TEXT_HTML)
                                .body(BodyInserters.fromResource(adminIndexResource))
                )
                .build();
    }

}
