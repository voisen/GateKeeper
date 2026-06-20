package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.enums.LoadBalanceMode;
import com.voisen.gatekeeper.model.RouteRuntimeConfig;
import com.voisen.gatekeeper.service.ILoadBalancerSelector;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 负载均衡选择器实现，支持轮询与加权随机两种策略。
 */
@Service
public class LoadBalancerSelectorImpl implements ILoadBalancerSelector {

    private final Map<String, AtomicInteger> roundRobinCounters = new ConcurrentHashMap<>();

    @Override
    public RouteRuntimeConfig.BackendNode select(RouteRuntimeConfig config, String sessionKey) {
        List<RouteRuntimeConfig.BackendNode> backends = config.getBackends().stream()
                .filter(RouteRuntimeConfig.BackendNode::isEnabled)
                .toList();
        if (backends.isEmpty()) {
            return null;
        }
        if (backends.size() == 1 || config.getLoadBalanceMode() == LoadBalanceMode.NONE) {
            return backends.getFirst();
        }
        return selectByMode(config, backends);
    }

    private RouteRuntimeConfig.BackendNode selectByMode(RouteRuntimeConfig config,
                                                        List<RouteRuntimeConfig.BackendNode> backends) {
        return switch (config.getLoadBalanceMode()) {
            case WEIGHTED -> selectWeighted(backends);
            case ROUND_ROBIN, NONE -> selectRoundRobin(config.getRouteId(), backends);
        };
    }

    private RouteRuntimeConfig.BackendNode selectRoundRobin(String routeId,
                                                            List<RouteRuntimeConfig.BackendNode> backends) {
        AtomicInteger counter = roundRobinCounters.computeIfAbsent(routeId, k -> new AtomicInteger(0));
        int index = Math.floorMod(counter.getAndIncrement(), backends.size());
        return backends.get(index);
    }

    private RouteRuntimeConfig.BackendNode selectWeighted(List<RouteRuntimeConfig.BackendNode> backends) {
        int totalWeight = backends.stream().mapToInt(RouteRuntimeConfig.BackendNode::getWeight).sum();
        if (totalWeight <= 0) {
            return backends.getFirst();
        }
        int random = java.util.concurrent.ThreadLocalRandom.current().nextInt(totalWeight);
        int current = 0;
        for (RouteRuntimeConfig.BackendNode backend : backends) {
            current += backend.getWeight();
            if (random < current) {
                return backend;
            }
        }
        return backends.getLast();
    }

    @Override
    public void retainRoutes(Set<String> activeRouteIds) {
        if (activeRouteIds == null || activeRouteIds.isEmpty()) {
            roundRobinCounters.clear();
            return;
        }
        roundRobinCounters.keySet().removeIf(routeId -> !activeRouteIds.contains(routeId));
    }
}
