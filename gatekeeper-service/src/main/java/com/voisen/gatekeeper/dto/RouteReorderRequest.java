package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 路由排序请求，按列表顺序更新 sort_order。
 */
@Data
public class RouteReorderRequest {

    @NotEmpty
    private List<String> routeIds;
}
