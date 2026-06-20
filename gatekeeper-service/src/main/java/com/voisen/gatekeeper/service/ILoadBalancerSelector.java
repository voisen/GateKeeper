package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.model.RouteRuntimeConfig;

import java.util.Set;

/**
 * 负载均衡选择器接口，根据路由配置从后端节点中选取目标节点。
 */
public interface ILoadBalancerSelector {

    /**
     * 从路由的后端节点中选择一个可用节点。
     *
     * @param config     路由运行时配置
     * @param sessionKey 会话粘性键（预留，当前按负载均衡模式选择）
     */
    RouteRuntimeConfig.BackendNode select(RouteRuntimeConfig config, String sessionKey);

    /**
     * 移除已不存在路由的轮询计数器，避免内存泄漏。
     */
    void retainRoutes(Set<String> activeRouteIds);
}
