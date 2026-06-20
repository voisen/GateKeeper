package com.voisen.gatekeeper.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GatewayMonitorProperties.class)
public class GatewayMonitorConfiguration {
}
