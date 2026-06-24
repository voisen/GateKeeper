package com.voisen.gatekeeper.enums;

/**
 * 网关解析客户端 IP 的来源策略。
 */
public enum ClientIpSourceMode {
    /** 使用 TCP 连接对端地址（实际客户端或直连代理 IP） */
    REMOTE,
    /** 按配置顺序读取指定请求头 */
    HEADER
}
