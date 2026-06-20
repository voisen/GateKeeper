package com.voisen.gatekeeper.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.voisen.gatekeeper.dto.ErrorConfigRequest;
import com.voisen.gatekeeper.entity.GatewayErrorConfig;
import com.voisen.gatekeeper.mapper.GatewayErrorConfigMapper;
import com.voisen.gatekeeper.service.IGatewayErrorConfigService;
import com.voisen.gatekeeper.service.IGatewayRouteConfigService;
import com.voisen.gatekeeper.util.ErrorCodeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 网关全局错误页配置服务实现。
 */
@Service
@RequiredArgsConstructor
public class GatewayErrorConfigServiceImpl implements IGatewayErrorConfigService {

    private final GatewayErrorConfigMapper errorConfigMapper;
    private final IGatewayRouteConfigService routeConfigService;

    @Override
    public List<GatewayErrorConfig> listGlobalErrors() {
        return errorConfigMapper.selectList(new LambdaQueryWrapper<>());
    }

    @Override
    @Transactional
    public GatewayErrorConfig saveGlobalError(ErrorConfigRequest request) {
        return saveError(request);
    }

    @Override
    public GatewayErrorConfig findGlobalError(String errorCode) {
        GatewayErrorConfig config = errorConfigMapper.selectOne(new LambdaQueryWrapper<GatewayErrorConfig>()
                .eq(GatewayErrorConfig::getErrorCode, ErrorCodeUtils.normalizeCategory(errorCode)));
        if (config == null) {
            throw new IllegalArgumentException("Global error config not found: " + errorCode);
        }
        return config;
    }

    @Override
    public GatewayErrorConfig getError(Long id) {
        GatewayErrorConfig config = errorConfigMapper.selectById(id);
        if (config == null) {
            throw new IllegalArgumentException("Error config not found: " + id);
        }
        return config;
    }

    @Override
    @Transactional
    public GatewayErrorConfig updateError(Long id, ErrorConfigRequest request) {
        GatewayErrorConfig existing = getError(id);
        existing.setErrorCode(ErrorCodeUtils.normalizeCategory(request.getErrorCode()));
        existing.setPageUrl(request.getPageUrl());
        errorConfigMapper.updateById(existing);
        routeConfigService.refreshRuntime();
        return existing;
    }

    @Override
    @Transactional
    public void deleteError(Long id) {
        errorConfigMapper.deleteById(id);
        routeConfigService.refreshRuntime();
    }

    private GatewayErrorConfig saveError(ErrorConfigRequest request) {
        String normalizedCode = ErrorCodeUtils.normalizeCategory(request.getErrorCode());
        GatewayErrorConfig existing = errorConfigMapper.selectOne(new LambdaQueryWrapper<GatewayErrorConfig>()
                .eq(GatewayErrorConfig::getErrorCode, normalizedCode));

        GatewayErrorConfig entity = existing == null ? new GatewayErrorConfig() : existing;
        entity.setErrorCode(normalizedCode);
        entity.setPageUrl(request.getPageUrl());
        if (existing == null) {
            errorConfigMapper.insert(entity);
        } else {
            errorConfigMapper.updateById(entity);
        }
        routeConfigService.refreshRuntime();
        return entity;
    }
}
