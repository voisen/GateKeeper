package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.AdminUserCreateRequest;
import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.AdminUserUpdateRequest;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.ResetPasswordRequest;
import com.voisen.gatekeeper.service.IAdminAuthService;
import com.voisen.gatekeeper.service.IAdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;

import java.util.List;

/**
 * 管理后台用户管理接口，提供用户 CRUD 与密码重置能力。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final IAdminUserService adminUserService;
    private final IAdminAuthService adminAuthService;

    /**
     * 查询全部管理后台用户。
     */
    @GetMapping
    public ApiResult<List<AdminUserResponse>> listUsers() {
        return ApiResult.ok(adminUserService.listUsers());
    }

    /**
     * 按 ID 查询用户信息。
     */
    @GetMapping("/{id}")
    public ApiResult<AdminUserResponse> getUser(@PathVariable Long id) {
        return ApiResult.ok(adminUserService.getUser(id));
    }

    /**
     * 创建新的管理后台用户。
     */
    @PostMapping
    public ApiResult<AdminUserResponse> createUser(@Valid @RequestBody AdminUserCreateRequest request) {
        return ApiResult.ok(adminUserService.createUser(request));
    }

    /**
     * 按 ID 更新用户信息。
     */
    @PostMapping("/{id}/update")
    public ApiResult<AdminUserResponse> updateUser(@PathVariable Long id,
                                                   @Valid @RequestBody AdminUserUpdateRequest request) {
        return ApiResult.ok(adminUserService.updateUser(id, request));
    }

    /**
     * 删除指定用户，禁止删除当前登录用户自身。
     */
    @PostMapping("/{id}/delete")
    public ApiResult<Void> deleteUser(@PathVariable Long id, ServerWebExchange exchange) {
        IAdminAuthService.AdminSession session = adminAuthService.requireSession(
                adminAuthService.extractToken(exchange.getRequest()));
        adminUserService.deleteUser(id, session.userId());
        return ApiResult.ok(null);
    }

    /**
     * 重置指定用户密码。
     */
    @PostMapping("/{id}/password")
    public ApiResult<Void> resetPassword(@PathVariable Long id,
                                         @Valid @RequestBody ResetPasswordRequest request) {
        adminUserService.resetPassword(id, request);
        return ApiResult.ok(null);
    }
}
