package com.voisen.gatekeeper.dto;

import com.voisen.gatekeeper.validation.ClientPasswordDigest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理员重置指定用户密码请求。
 */
@Data
public class ResetPasswordRequest {

    /** 新密码 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String newPassword;
}
