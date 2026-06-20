package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 管理后台登录成功响应。
 */
@Data
@Builder
public class LoginResponse {

    /** 会话 Token */
    private String token;
    /** Token 有效期（秒） */
    private long expireInSeconds;
    /** 当前登录用户信息 */
    private AdminUserResponse user;
}
