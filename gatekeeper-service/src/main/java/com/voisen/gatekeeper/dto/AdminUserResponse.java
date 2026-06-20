package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 管理后台用户信息响应。
 */
@Data
@Builder
public class AdminUserResponse {

    /** 用户主键 ID */
    private Long id;
    /** 用户名 */
    private String username;
    /** 是否启用 */
    private Boolean enabled;
    /** 是否为首次初始化创建的管理员 */
    private Boolean initialAdmin;
    /** 创建时间 */
    private String createdAt;
    /** 最后更新时间 */
    private String updatedAt;
}
