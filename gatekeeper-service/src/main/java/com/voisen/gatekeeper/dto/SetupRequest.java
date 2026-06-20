package com.voisen.gatekeeper.dto;

import com.voisen.gatekeeper.validation.ClientPasswordDigest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 首次初始化管理后台请求，创建初始管理员账号。
 */
@Data
public class SetupRequest {

    /** 初始管理员用户名，3-32 个字符 */
    @NotBlank
    @Size(min = 3, max = 32)
    private String username;
    /** 前端 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String password;
    /** 确认密码摘要，需与 password 一致 */
    @NotBlank
    @ClientPasswordDigest
    private String confirmPassword;
}
