package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 网关路由详情响应。
 */
@Data
@Builder
public class RouteResponse {

    /** 路由主键 ID */
    private Long id;
    /** 路由唯一标识 */
    private String routeId;
    /** 路由展示名称 */
    private String name;
    /** 匹配路径模式 */
    private String pathPattern;
    /** 路径匹配方式 */
    private String pathMatchType;
    /** 路由排序序号 */
    private Integer sortOrder;
    /** 协议类型 */
    private String protocol;
    /** 转发前剥离的路径前缀层数 */
    private Integer stripPrefix;
    /** 路径重写正则表达式 */
    private String rewritePathRegex;
    /** 路径重写替换目标 */
    private String rewritePathReplacement;
    /** 负载均衡模式 */
    private String loadBalanceMode;
    /** 是否启用会话粘性 */
    private Boolean sessionSticky;
    /** 是否启用路由 */
    private Boolean enabled;
    /** 是否启用上游鉴权 */
    private Boolean authEnabled;
    /** 鉴权方式 */
    private String authType;
    /** Token 所在请求头名称 */
    private String tokenHeader;
    /** Token 所在查询参数名 */
    private String tokenQueryParam;
    /** Token 所在 Cookie 名称 */
    private String tokenCookie;
    /** HTTP 鉴权上游校验 URL */
    private String upstreamAuthUrl;
    /** RPC 鉴权上游服务名 */
    private String upstreamRpcAuthService;
    /** 上游撤销 token 缓存时使用的鉴权 Token */
    private String tokenRevokeAuthToken;
    /** 未登录时跳转的登录页 URL */
    private String loginUrl;
    /** 登录后回跳地址参数名 */
    private String returnUrlParam;
    /** 免鉴权路径列表 */
    private List<String> authExcludePaths;
    /** 认证 Host 豁免白名单，命中则跳过认证 */
    private List<String> authHostWhitelist;
    /** 允许转发的请求头白名单 */
    private List<String> forwardHeaderNames;
    /** 转发时附加或覆盖的自定义请求头 */
    private Map<String, String> customRequestHeaders;
    /** 是否忽略上游 HTTPS 证书校验 */
    private Boolean ignoreSslVerification;
    /** 连接上游超时（毫秒） */
    private Integer connectTimeoutMs;
    /** 读取上游响应超时（毫秒） */
    private Integer readTimeoutMs;
    /** 向上游发送请求超时（毫秒） */
    private Integer sendTimeoutMs;
    /** 允许客户端请求体最大字节数 */
    private Long maxClientBodyBytes;
    /** 是否对 JSON / 文本响应启用 gzip 压缩 */
    private Boolean responseCompressionEnabled;
    /** 响应体达到该字节数后才压缩 */
    private Integer responseCompressionMinBytes;
    /** 允许压缩的 Content-Type 白名单；null/空 表示使用全局默认 */
    private List<String> responseCompressionContentTypes;
    /** 后端实例列表 */
    private List<BackendResponse> backends;

    /**
     * 路由后端实例信息。
     */
    @Data
    @Builder
    public static class BackendResponse {
        /** 后端主键 ID */
        private Long id;
        /** 后端服务 URI */
        private String uri;
        /** 权重 */
        private Integer weight;
        /** 是否启用 */
        private Boolean enabled;
        /** 排序序号 */
        private Integer sortOrder;
    }
}
