package com.voisen.gatekeeper.enums;

/**
 * 路由后端负载均衡模式。
 */
public enum LoadBalanceMode {
    /** 不使用负载均衡，仅单后端 */
    NONE,
    /** 轮询 */
    ROUND_ROBIN,
    /** 加权轮询 */
    WEIGHTED
}
