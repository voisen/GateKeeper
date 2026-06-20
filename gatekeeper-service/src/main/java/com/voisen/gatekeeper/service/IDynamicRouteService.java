package com.voisen.gatekeeper.service;

/**
 * 动态路由服务接口，负责将数据库中的路由配置同步到 Spring Cloud Gateway 运行时。
 */
public interface IDynamicRouteService {

    /**
     * 刷新 Gateway 路由：清除旧路由并重新注册所有已启用的路由定义。
     */
    void refreshRoutes();
}
