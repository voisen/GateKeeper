package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 登录日志条目。
 */
@Data
@Builder
public class AdminLoginLogResponse {

    private Long id;
    private String username;
    private boolean success;
    private String reason;
    private String clientIp;
    private String createdAt;
}
