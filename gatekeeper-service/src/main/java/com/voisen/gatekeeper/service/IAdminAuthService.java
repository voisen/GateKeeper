package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.ChangePasswordRequest;
import com.voisen.gatekeeper.dto.LoginRequest;
import com.voisen.gatekeeper.dto.LoginResponse;
import com.voisen.gatekeeper.dto.SetupRequest;
import org.springframework.http.server.reactive.ServerHttpRequest;

/**
 * 管理后台认证服务接口，负责登录、登出、会话校验与初始设置。
 */
public interface IAdminAuthService {

    /**
     * 管理员登录，验证凭据后创建会话。
     */
    LoginResult login(LoginRequest request, String clientIp);

    /**
     * 登出，删除指定 token 对应的会话。
     */
    void logout(String token);

    /**
     * 获取当前登录用户信息。
     */
    AdminUserResponse currentUser(String token);

    /**
     * 修改当前用户密码，成功后使当前会话失效。
     */
    void changePassword(String token, ChangePasswordRequest request);

    /**
     * 校验会话有效性，无效时抛出未授权异常。
     */
    AdminSession requireSession(String token);

    /**
     * 获取会话信息，token 无效或过期或 IP 不匹配时返回 null。
     */
    AdminSession getSession(String token, String clientIp);

    /**
     * 获取会话信息，仅校验 token 有效性（无 IP 绑定检查）。
     */
    AdminSession getSession(String token);

    /**
     * 从请求中提取管理员 token（Cookie 或 Authorization Bearer）。
     */
    String extractToken(ServerHttpRequest request);

    /**
     * 完成首次设置并自动登录。
     */
    LoginResult setupAndLogin(SetupRequest request, String clientIp);

    /**
     * 清理已过期的管理员会话，返回删除条数。
     */
    int cleanupExpiredSessions();

    /**
     * 已验证的管理员会话信息。
     */
    record AdminSession(Long userId, String username) {
    }

    /**
     * 登录成功结果，包含 token 与响应体。
     */
    record LoginResult(String token, LoginResponse response) {
    }
}
