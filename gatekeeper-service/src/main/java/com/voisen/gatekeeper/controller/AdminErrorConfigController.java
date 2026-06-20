package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.ErrorConfigRequest;
import com.voisen.gatekeeper.entity.GatewayErrorConfig;
import com.voisen.gatekeeper.service.IGatewayErrorConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理后台错误页配置接口，支持全局与路由级错误页管理。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/error-config")
@RequiredArgsConstructor
public class AdminErrorConfigController {

    private final IGatewayErrorConfigService errorConfigService;

    /**
     * 查询全局错误页配置列表。
     */
    @GetMapping("/global")
    public ApiResult<List<GatewayErrorConfig>> listGlobalErrors() {
        return ApiResult.ok(errorConfigService.listGlobalErrors());
    }

    /**
     * 新增全局错误页配置。
     */
    @PostMapping("/global")
    public ApiResult<GatewayErrorConfig> saveGlobalError(@Valid @RequestBody ErrorConfigRequest request) {
        return ApiResult.ok(errorConfigService.saveGlobalError(request));
    }

    /**
     * 按错误码更新全局错误页配置。
     */
    @PostMapping("/global/{errorCode}/update")
    public ApiResult<GatewayErrorConfig> updateGlobalError(@PathVariable String errorCode,
                                                           @Valid @RequestBody ErrorConfigRequest request) {
        GatewayErrorConfig existing = errorConfigService.findGlobalError(errorCode);
        request.setErrorCode(errorCode);
        return ApiResult.ok(errorConfigService.updateError(existing.getId(), request));
    }

    /**
     * 按 ID 查询错误页配置。
     */
    @GetMapping("/{id}")
    public ApiResult<GatewayErrorConfig> getError(@PathVariable Long id) {
        return ApiResult.ok(errorConfigService.getError(id));
    }

    /**
     * 按 ID 更新错误页配置。
     */
    @PostMapping("/{id}/update")
    public ApiResult<GatewayErrorConfig> updateError(@PathVariable Long id,
                                                     @Valid @RequestBody ErrorConfigRequest request) {
        return ApiResult.ok(errorConfigService.updateError(id, request));
    }

    /**
     * 按 ID 删除错误页配置。
     */
    @PostMapping("/{id}/delete")
    public ApiResult<Void> deleteError(@PathVariable Long id) {
        errorConfigService.deleteError(id);
        return ApiResult.ok(null);
    }
}
