package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.RouteCreateRequest;
import com.voisen.gatekeeper.dto.RouteExportDocument;
import com.voisen.gatekeeper.dto.RouteImportRequest;
import com.voisen.gatekeeper.dto.RouteImportResult;
import com.voisen.gatekeeper.dto.RouteReorderRequest;
import com.voisen.gatekeeper.dto.RouteResponse;

import java.util.List;

/**
 * 网关路由配置管理服务接口，负责路由 CRUD 及运行时刷新。
 */
public interface IGatewayRouteConfigService {

    /**
     * 查询所有路由配置列表。
     */
    List<RouteResponse> listRoutes();

    /**
     * 根据路由 ID 查询单条路由配置。
     */
    RouteResponse getRoute(String routeId);

    /**
     * 创建新路由并刷新 Gateway 运行时。
     */
    RouteResponse createRoute(RouteCreateRequest request);

    /**
     * 更新已有路由并刷新 Gateway 运行时。
     */
    RouteResponse updateRoute(String routeId, RouteCreateRequest request);

    /**
     * 删除路由并刷新 Gateway 运行时。
     */
    void deleteRoute(String routeId);

    /**
     * 批量删除路由并刷新 Gateway 运行时。
     */
    void deleteRoutes(List<String> routeIds);

    /**
     * 启用或禁用路由并刷新 Gateway 运行时。
     */
    RouteResponse updateRouteStatus(String routeId, boolean enabled);

    /**
     * 刷新路由配置缓存与 Gateway 动态路由。
     */
    void refreshRuntime();

    /**
     * 导出路由配置（可按 routeId 筛选）。
     */
    RouteExportDocument exportRoutes(List<String> routeIds);

    /**
     * 批量导入路由配置。
     */
    RouteImportResult importRoutes(RouteImportRequest request);

    /**
     * 按给定顺序更新路由 sort_order。
     */
    void reorderRoutes(RouteReorderRequest request);
}
