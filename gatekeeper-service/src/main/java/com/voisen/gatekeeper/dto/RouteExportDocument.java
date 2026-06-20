package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 路由配置导出文档。
 */
@Data
@Builder
public class RouteExportDocument {

    private int version;
    private String exportedAt;
    private List<RouteCreateRequest> routes;
}
