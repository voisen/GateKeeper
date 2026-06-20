package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新路由启用状态请求。
 */
@Data
public class RouteStatusRequest {

    /** 是否启用路由 */
    @NotNull
    private Boolean enabled;
}
