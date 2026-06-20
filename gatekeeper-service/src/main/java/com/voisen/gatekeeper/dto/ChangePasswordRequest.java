package com.voisen.gatekeeper.dto;

import com.voisen.gatekeeper.validation.ClientPasswordDigest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 当前登录用户修改密码请求。
 */
@Data
public class ChangePasswordRequest {

    /** 原密码 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String oldPassword;
    /** 新密码 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String newPassword;
}
