package com.voisen.gatekeeper.service.impl;

import cn.hutool.json.JSONUtil;
import com.voisen.gatekeeper.dto.SystemSettingsRequest;
import com.voisen.gatekeeper.dto.SystemSettingsResponse;
import com.voisen.gatekeeper.entity.GatewaySystemSettings;
import com.voisen.gatekeeper.enums.ClientIpSourceMode;
import com.voisen.gatekeeper.mapper.GatewaySystemSettingsMapper;
import com.voisen.gatekeeper.model.ClientIpSourceConfig;
import com.voisen.gatekeeper.service.ISystemSettingsService;
import com.voisen.gatekeeper.support.ClientIpResolver;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemSettingsServiceImpl implements ISystemSettingsService {

    private static final long SETTINGS_ID = 1L;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GatewaySystemSettingsMapper settingsMapper;
    private final ClientIpResolver clientIpResolver;

    @PostConstruct
    void loadSettingsOnStartup() {
        clientIpResolver.updateConfig(toRuntimeConfig(loadOrCreateEntity()));
    }

    @Override
    public SystemSettingsResponse getSettings() {
        return toResponse(loadOrCreateEntity());
    }

    @Override
    @Transactional
    public SystemSettingsResponse updateSettings(SystemSettingsRequest request) {
        ClientIpSourceMode mode = parseMode(request.getClientIpSourceMode());
        List<String> headerNames = normalizeHeaderNames(request.getClientIpHeaderNames());
        if (mode == ClientIpSourceMode.HEADER && headerNames.isEmpty()) {
            throw new IllegalArgumentException("HEADER 模式下请至少配置一个请求头名称");
        }

        GatewaySystemSettings entity = loadOrCreateEntity();
        entity.setClientIpSourceMode(mode.name());
        entity.setClientIpHeaderNames(JSONUtil.toJsonStr(headerNames));
        entity.setUpdatedAt(now());
        settingsMapper.updateById(entity);

        clientIpResolver.updateConfig(toRuntimeConfig(entity));
        return toResponse(entity);
    }

    @Override
    public ClientIpSourceConfig getClientIpSourceConfig() {
        return toRuntimeConfig(loadOrCreateEntity());
    }

    private GatewaySystemSettings loadOrCreateEntity() {
        GatewaySystemSettings entity = settingsMapper.selectById(SETTINGS_ID);
        if (entity != null) {
            return entity;
        }
        GatewaySystemSettings created = new GatewaySystemSettings();
        created.setId(SETTINGS_ID);
        created.setClientIpSourceMode(ClientIpSourceMode.REMOTE.name());
        created.setClientIpHeaderNames("[]");
        created.setUpdatedAt(now());
        settingsMapper.insert(created);
        return created;
    }

    private ClientIpSourceConfig toRuntimeConfig(GatewaySystemSettings entity) {
        ClientIpSourceMode mode = parseMode(entity.getClientIpSourceMode());
        List<String> headerNames = parseHeaderNames(entity.getClientIpHeaderNames());
        if (mode == ClientIpSourceMode.HEADER && headerNames.isEmpty()) {
            return ClientIpSourceConfig.remoteDefault();
        }
        return ClientIpSourceConfig.builder()
                .mode(mode)
                .headerNames(headerNames)
                .build();
    }

    private SystemSettingsResponse toResponse(GatewaySystemSettings entity) {
        return SystemSettingsResponse.builder()
                .clientIpSourceMode(parseMode(entity.getClientIpSourceMode()).name())
                .clientIpHeaderNames(parseHeaderNames(entity.getClientIpHeaderNames()))
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ClientIpSourceMode parseMode(String value) {
        if (!StringUtils.hasText(value)) {
            return ClientIpSourceMode.REMOTE;
        }
        try {
            return ClientIpSourceMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的客户端 IP 来源模式: " + value);
        }
    }

    private List<String> parseHeaderNames(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return normalizeHeaderNames(JSONUtil.toList(json, String.class));
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<String> normalizeHeaderNames(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> normalized = new ArrayList<>();
        for (String value : values) {
            if (!StringUtils.hasText(value)) {
                continue;
            }
            String header = value.trim();
            if (!normalized.contains(header)) {
                normalized.add(header);
            }
        }
        return normalized;
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }
}
