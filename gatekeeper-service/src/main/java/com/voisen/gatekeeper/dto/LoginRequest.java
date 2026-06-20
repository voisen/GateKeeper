package com.voisen.gatekeeper.dto;

import com.voisen.gatekeeper.validation.ClientPasswordDigest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理后台登录请求。
 */
@Data
public class LoginRequest {

    /** 用户名 */
    @NotBlank
    private String username;
    /** 前端 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String password;
}
