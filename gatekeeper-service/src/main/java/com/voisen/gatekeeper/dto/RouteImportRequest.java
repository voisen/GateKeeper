package com.voisen.gatekeeper.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 导入路由配置请求。
 */
@Data
public class RouteImportRequest {

    @NotEmpty
    @Valid
    private List<RouteCreateRequest> routes;

    /** 已存在 routeId 时是否覆盖更新 */
    private boolean overwrite = false;
}
