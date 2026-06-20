package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.ErrorConfigRequest;
import com.voisen.gatekeeper.entity.GatewayErrorConfig;

import java.util.List;

/**
 * 网关全局错误页配置服务接口。
 */
public interface IGatewayErrorConfigService {

    /**
     * 查询所有全局错误页配置。
     */
    List<GatewayErrorConfig> listGlobalErrors();

    /**
     * 保存或更新全局错误页配置。
     */
    GatewayErrorConfig saveGlobalError(ErrorConfigRequest request);

    /**
     * 根据错误码查询全局错误页配置。
     */
    GatewayErrorConfig findGlobalError(String errorCode);

    /**
     * 根据主键 ID 查询错误页配置。
     */
    GatewayErrorConfig getError(Long id);

    /**
     * 更新错误页配置并刷新运行时。
     */
    GatewayErrorConfig updateError(Long id, ErrorConfigRequest request);

    /**
     * 删除错误页配置并刷新运行时。
     */
    void deleteError(Long id);
}
