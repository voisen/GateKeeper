package com.voisen.gatekeeper.dto;

import lombok.Data;

import java.util.List;

/**
 * 导出路由配置请求。
 */
@Data
public class RouteExportRequest {

    /** 要导出的 routeId 列表；为空则导出全部 */
    private List<String> routeIds;
}
