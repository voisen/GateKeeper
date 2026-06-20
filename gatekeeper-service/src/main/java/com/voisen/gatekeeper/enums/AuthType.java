package com.voisen.gatekeeper.enums;

/**
 * 路由上游鉴权方式。
 */
public enum AuthType {
    /** HTTP 远程校验 Token */
    HTTP,
    /** RPC 调用上游鉴权服务 */
    RPC
}
