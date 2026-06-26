package com.voisen.gatekeeper.controller;

import com.voisen.gatekeeper.constant.GatewayConstants;
import com.voisen.gatekeeper.dto.ApiResult;
import com.voisen.gatekeeper.dto.RouteBatchDeleteRequest;
import com.voisen.gatekeeper.dto.RouteCreateRequest;
import com.voisen.gatekeeper.dto.RouteExportDocument;
import com.voisen.gatekeeper.dto.RouteExportRequest;
import com.voisen.gatekeeper.dto.RouteImportRequest;
import com.voisen.gatekeeper.dto.RouteImportResult;
import com.voisen.gatekeeper.dto.RouteReorderRequest;
import com.voisen.gatekeeper.dto.RouteResponse;
import com.voisen.gatekeeper.dto.RouteStatusRequest;
import com.voisen.gatekeeper.service.IGatewayRouteConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理后台路由配置接口，提供路由 CRUD 与状态切换。
 */
@RestController
@RequestMapping(GatewayConstants.ADMIN_PATH_PREFIX + "/routes")
@RequiredArgsConstructor
public class AdminRouteController {

    private final IGatewayRouteConfigService routeConfigService;

    /**
     * 查询全部路由列表。
     */
    @GetMapping
    public ApiResult<List<RouteResponse>> listRoutes() {
        return ApiResult.ok(routeConfigService.listRoutes());
    }

    /**
     * 按 routeId 查询路由详情。
     */
    @GetMapping("/{routeId}")
    public ApiResult<RouteResponse> getRoute(@PathVariable String routeId) {
        return ApiResult.ok(routeConfigService.getRoute(routeId));
    }

    /**
     * 创建新路由。
     */
    @PostMapping
    public ApiResult<RouteResponse> createRoute(@Valid @RequestBody RouteCreateRequest request) {
        return ApiResult.ok(routeConfigService.createRoute(request));
    }

    /**
     * 按 routeId 更新路由配置。
     */
    @PostMapping("/{routeId}/update")
    public ApiResult<RouteResponse> updateRoute(@PathVariable String routeId,
                                                @Valid @RequestBody RouteCreateRequest request) {
        return ApiResult.ok(routeConfigService.updateRoute(routeId, request));
    }

    /**
     * 启用或禁用指定路由。
     */
    @PostMapping("/{routeId}/status")
    public ApiResult<RouteResponse> updateRouteStatus(@PathVariable String routeId,
                                                      @Valid @RequestBody RouteStatusRequest request) {
        return ApiResult.ok(routeConfigService.updateRouteStatus(routeId, request.getEnabled()));
    }

    /**
     * 批量删除路由。
     */
    @PostMapping("/batch/delete")
    public ApiResult<Void> deleteRoutes(@Valid @RequestBody RouteBatchDeleteRequest request) {
        routeConfigService.deleteRoutes(request.getRouteIds());
        return ApiResult.ok(null);
    }

    /**
     * 删除指定路由。
     */
    @PostMapping("/{routeId}/delete")
    public ApiResult<Void> deleteRoute(@PathVariable String routeId) {
        routeConfigService.deleteRoute(routeId);
        return ApiResult.ok(null);
    }

    /**
     * 刷新运行时路由缓存，使配置立即生效。
     */
    @PostMapping("/refresh")
    public ApiResult<Void> refreshRoutes() {
        routeConfigService.refreshRuntime();
        return ApiResult.ok(null);
    }

    /**
     * 导出路由配置为 JSON 文档。
     */
    @PostMapping("/export")
    public ApiResult<RouteExportDocument> exportRoutes(@RequestBody(required = false) RouteExportRequest request) {
        List<String> routeIds = request == null ? null : request.getRouteIds();
        return ApiResult.ok(routeConfigService.exportRoutes(routeIds));
    }

    /**
     * 从 JSON 文档批量导入路由配置。
     */
    @PostMapping("/import")
    public ApiResult<RouteImportResult> importRoutes(@Valid @RequestBody RouteImportRequest request) {
        return ApiResult.ok(routeConfigService.importRoutes(request));
    }

    /**
     * 更新路由匹配顺序。
     */
    @PostMapping("/reorder")
    public ApiResult<Void> reorderRoutes(@Valid @RequestBody RouteReorderRequest request) {
        routeConfigService.reorderRoutes(request);
        return ApiResult.ok(null);
    }
}
