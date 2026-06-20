package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.AdminUserCreateRequest;
import com.voisen.gatekeeper.dto.AdminUserResponse;
import com.voisen.gatekeeper.dto.AdminUserUpdateRequest;
import com.voisen.gatekeeper.dto.ChangePasswordRequest;
import com.voisen.gatekeeper.dto.ResetPasswordRequest;
import com.voisen.gatekeeper.entity.GatewayAdminUser;

import java.util.List;

/**
 * 管理后台用户服务接口，负责管理员账号的 CRUD 与密码管理。
 */
public interface IAdminUserService {

    /**
     * 判断系统是否尚未完成首次管理员初始化。
     */
    boolean isSetupRequired();

    /**
     * 创建首个管理员账号（仅允许在系统未初始化时调用）。
     */
    AdminUserResponse setupInitialAdmin(String username, String password);

    /**
     * 查询所有管理员用户列表。
     */
    List<AdminUserResponse> listUsers();

    /**
     * 根据 ID 查询管理员用户。
     */
    AdminUserResponse getUser(Long id);

    /**
     * 创建新的管理员用户。
     */
    AdminUserResponse createUser(AdminUserCreateRequest request);

    /**
     * 更新管理员用户信息（如启用/禁用状态）。
     */
    AdminUserResponse updateUser(Long id, AdminUserUpdateRequest request);

    /**
     * 删除管理员用户，不允许删除当前登录用户或初始管理员。
     */
    void deleteUser(Long id, Long currentUserId);

    /**
     * 修改当前用户密码（需验证旧密码）。
     */
    void changePassword(Long userId, ChangePasswordRequest request);

    /**
     * 重置指定用户密码（管理员操作，无需旧密码）。
     */
    void resetPassword(Long userId, ResetPasswordRequest request);

    /**
     * 根据用户名查询用户实体。
     */
    GatewayAdminUser findByUsername(String username);

    /**
     * 根据 ID 查询用户实体，不存在时抛出异常。
     */
    GatewayAdminUser findByIdOrThrow(Long id);

    /**
     * 使指定用户的所有登录会话失效。
     */
    void invalidateUserSessions(Long userId);

    /**
     * 将用户实体转换为响应 DTO。
     */
    AdminUserResponse toResponse(GatewayAdminUser user);

    /**
     * 判断会话是否已过期。
     */
    boolean isSessionExpired(String expireAt);

    /**
     * 计算会话过期时间字符串。
     */
    String sessionExpireAt(int hours);

    /**
     * 返回当前时间的格式化字符串。
     */
    String currentTime();
}
