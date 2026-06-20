package com.voisen.gatekeeper.dto;

import com.voisen.gatekeeper.validation.ClientPasswordDigest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建管理后台用户请求。
 */
@Data
public class AdminUserCreateRequest {

    /** 用户名，3-32 个字符 */
    @NotBlank
    @Size(min = 3, max = 32)
    private String username;
    /** 前端 SHA-256 摘要（hex） */
    @NotBlank
    @ClientPasswordDigest
    private String password;
    /** 是否启用，默认 true */
    private Boolean enabled = true;
}
