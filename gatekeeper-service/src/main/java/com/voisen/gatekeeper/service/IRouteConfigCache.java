package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;

import java.util.Map;

/**
 * 路由运行时配置缓存接口，从数据库加载并缓存启用的路由及全局错误页配置。
 */
public interface IRouteConfigCache {

    /**
     * 从数据库重新加载路由配置与全局错误页，刷新内存缓存。
     */
    void refresh();

    /**
     * 根据路由 ID 获取运行时配置，不存在时返回 null。
     */
    RouteRuntimeConfig getByRouteId(String routeId);

    /**
     * 获取全局错误页映射（只读）。
     */
    Map<String, String> getGlobalErrorPages();

    /**
     * 解析 HTTP 状态码对应的全局错误页 URL。
     */
    String resolveErrorPage(String routeId, int statusCode);
}
