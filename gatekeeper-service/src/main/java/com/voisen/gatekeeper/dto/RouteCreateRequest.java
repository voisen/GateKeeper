package com.voisen.gatekeeper.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 创建或更新网关路由请求。
 */
@Data
public class RouteCreateRequest {

    /** 路由唯一标识 */
    @NotBlank
    private String routeId;
    /** 路由展示名称 */
    private String name;
    /** 匹配路径模式，如 /api/ 或 ~ \.php$ */
    @NotBlank
    private String pathPattern;
    /** 路径匹配方式，默认 PREFIX（nginx 前缀匹配） */
    private String pathMatchType = "PREFIX";
    /** 路由排序序号，越小越优先；由管理端排序维护 */
    private Integer sortOrder;
    /** 协议类型，默认 HTTP */
    private String protocol = "HTTP";
    /** 转发前剥离的路径前缀层数，默认 0 */
    private Integer stripPrefix = 0;
    /** 路径重写正则表达式 */
    private String rewritePathRegex;
    /** 路径重写替换目标 */
    private String rewritePathReplacement;
    /** 负载均衡模式，默认 ROUND_ROBIN */
    private String loadBalanceMode = "ROUND_ROBIN";
    /** 是否启用会话粘性，默认 false */
    private Boolean sessionSticky = false;
    /** 是否启用路由，默认 true */
    private Boolean enabled = true;

    /** 是否启用上游鉴权，默认 false */
    private Boolean authEnabled = false;
    /** 鉴权方式，默认 HTTP */
    private String authType = "HTTP";
    /** Token 所在请求头名称，默认 Authorization */
    private String tokenHeader = "Authorization";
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
    /** 登录后回跳地址参数名，默认 returnUrl */
    private String returnUrlParam = "returnUrl";
    /** 免鉴权路径列表 */
    private List<String> authExcludePaths;
    /** 认证 Host 豁免白名单，命中则跳过认证 */
    private List<String> authHostWhitelist;
    /** 允许转发的请求头白名单，null 表示转发全部 */
    private List<String> forwardHeaderNames;
    /** 转发时附加或覆盖的自定义请求头 */
    private Map<String, String> customRequestHeaders;
    /** 是否忽略上游 HTTPS 证书校验，默认 false */
    private Boolean ignoreSslVerification = false;
    /** 连接上游超时（毫秒），对应 nginx proxy_connect_timeout */
    private Integer connectTimeoutMs;
    /** 读取上游响应超时（毫秒），对应 nginx proxy_read_timeout */
    private Integer readTimeoutMs;
    /** 向上游发送请求超时（毫秒），对应 nginx proxy_send_timeout */
    private Integer sendTimeoutMs;
    /** 允许客户端请求体最大字节数，对应 nginx client_max_body_size */
    private Long maxClientBodyBytes;
    /** 是否对 JSON / 文本响应启用 gzip 压缩 */
    private Boolean responseCompressionEnabled = false;
    /** 响应体达到该字节数后才压缩；开启压缩时必填 */
    private Integer responseCompressionMinBytes;
    /** 允许压缩的 Content-Type 白名单；null/空 表示使用 application.yml 全局默认 */
    private List<String> responseCompressionContentTypes;

    /** 后端实例列表，至少一个 */
    @NotEmpty
    @Valid
    private List<BackendRequest> backends;

    /**
     * 路由后端实例配置。
     */
    @Data
    public static class BackendRequest {
        /** 后端服务 URI */
        @NotBlank
        private String uri;
        /** 权重，用于加权负载均衡，默认 1 */
        private Integer weight = 1;
        /** 是否启用，默认 true */
        private Boolean enabled = true;
        /** 排序序号，默认 0 */
        private Integer sortOrder = 0;
    }
}
