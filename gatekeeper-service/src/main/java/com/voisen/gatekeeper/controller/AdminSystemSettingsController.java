package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.SystemSettingsRequest;
import com.voisen.gatekeeper.dto.SystemSettingsResponse;
import com.voisen.gatekeeper.service.ISystemSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台系统设置接口。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/settings")
@RequiredArgsConstructor
public class AdminSystemSettingsController {

    private final ISystemSettingsService systemSettingsService;

    @GetMapping
    public ApiResult<SystemSettingsResponse> getSettings() {
        return ApiResult.ok(systemSettingsService.getSettings());
    }

    @PostMapping("/update")
    public ApiResult<SystemSettingsResponse> updateSettings(@Valid @RequestBody SystemSettingsRequest request) {
        return ApiResult.ok(systemSettingsService.updateSettings(request));
    }
}
