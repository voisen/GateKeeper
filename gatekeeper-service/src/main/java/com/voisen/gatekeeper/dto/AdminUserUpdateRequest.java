package com.voisen.gatekeeper.dto;

import lombok.Data;

/**
 * 更新管理后台用户请求。
 */
@Data
public class AdminUserUpdateRequest {

    /** 是否启用 */
    private Boolean enabled;
}
