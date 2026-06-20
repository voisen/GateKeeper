package com.voisen.gatekeeper;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(proxyBeanMethods = false)
@MapperScan("com.voisen.gatekeeper.mapper")
public class MapGatewayApplication {
    public static void main(String[] args) throws Exception {
        SpringApplication.run(MapGatewayApplication.class, args);
    }

}
