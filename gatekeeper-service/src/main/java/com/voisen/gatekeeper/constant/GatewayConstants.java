package com.voisen.gatekeeper.constant;

/**
 * 网关运行时与管理端共用的常量定义。
 */
public final class GatewayConstants {

    private GatewayConstants() {
    }

    /** 路由运行时配置在 Exchange 属性中的键名 */
    public static final String ROUTE_CONFIG_ATTR = "gatewayRouteConfig";
    /** 当前请求选中的后端实例在 Exchange 属性中的键名 */
    public static final String SELECTED_BACKEND_ATTR = "gatewaySelectedBackend";
    /** 会话粘性 Cookie 名称前缀 */
    public static final String STICKY_COOKIE_PREFIX = "GW_STICKY_";
    /** 占位 URI，用于尚未选定后端时的路由占位 */
    public static final String PLACEHOLDER_URI = "no://op";

    /** 管理端 API 前缀，禁止被转发路由占用 */
    public static final String ADMIN_PATH_PREFIX = "/gatekeeper-admin";
    /** 上游服务调用的认证辅助 API 前缀 */
    public static final String GATEWAY_AUTH_PATH_PREFIX = "/gateway-auth";
    /** 管理端登录会话 Token 的 Cookie 名称 */
    public static final String ADMIN_TOKEN_COOKIE = "GATEWAY_ADMIN_TOKEN";
    /** 路由元数据：向上游发送请求超时（毫秒） */
    public static final String SEND_TIMEOUT_ATTR = "send-timeout";
}
