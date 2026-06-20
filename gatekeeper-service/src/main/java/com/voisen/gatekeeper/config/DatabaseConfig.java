package com.voisen.gatekeeper.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DatabaseConfig {

    private final DataSourceProperties dataSourceProperties;

    @PostConstruct
    void init() throws IOException {
        String url = dataSourceProperties.getUrl();
        if (url == null){
            return;
        }
        if (url.startsWith("jdbc:sqlite")){
            Path dbPath = Path.of("data", "gateway.db");
            Files.createDirectories(dbPath.getParent());
        }
    }
}
