package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 网关路由配置实体，对应表 gateway_route。
 */
@Data
@TableName("gateway_route")
public class GatewayRoute {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 路由唯一标识 */
    private String routeId;
    /** 路由展示名称 */
    private String name;
    /** 匹配路径模式 */
    private String pathPattern;
    /** 路径匹配方式，与 nginx location 修饰符对应 */
    private String pathMatchType;
    /** 路由排序序号，越小越优先匹配 */
    private Integer sortOrder;
    /** 协议类型，如 HTTP、RPC */
    private String protocol;
    /** 转发前剥离的路径前缀层数 */
    private Integer stripPrefix;
    /** 路径重写正则表达式 */
    @TableField("rewrite_path_from")
    private String rewritePathRegex;
    /** 路径重写替换目标 */
    @TableField("rewrite_path_to")
    private String rewritePathReplacement;
    /** 负载均衡模式 */
    private String loadBalanceMode;
    /** 是否启用会话粘性，1 启用，0 禁用 */
    private Integer sessionSticky;
    /** 是否启用路由，1 启用，0 禁用 */
    private Integer enabled;
    /** 是否启用上游鉴权，1 启用，0 禁用 */
    private Integer authEnabled;
    /** 鉴权方式，如 HTTP、RPC */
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
    /** 免鉴权路径，JSON 数组字符串 */
    private String authExcludePaths;
    /** 认证 Host 豁免白名单，命中则跳过认证 */
    private String authHostWhitelist;
    /** 允许转发的请求头白名单，JSON 数组；null/空 表示转发全部 */
    private String forwardHeaderNames;
    /** 转发时附加或覆盖的自定义请求头，JSON 对象 */
    private String customRequestHeaders;
    /** 是否忽略上游 HTTPS 证书校验，1 忽略，0 校验 */
    private Integer ignoreSslVerification;
    /** 连接上游超时（毫秒），null 表示使用全局默认 */
    private Integer connectTimeoutMs;
    /** 读取上游响应超时（毫秒），null 表示使用全局默认 */
    private Integer readTimeoutMs;
    /** 向上游发送请求超时（毫秒），null 表示使用全局默认 */
    private Integer sendTimeoutMs;
    /** 允许客户端请求体最大字节数，null 表示不限制 */
    private Long maxClientBodyBytes;
    /** 是否对响应启用 gzip 压缩，1 启用，0 禁用 */
    private Integer responseCompressionEnabled;
    /** 响应体达到该字节数后才压缩，null 表示使用全局默认 */
    private Integer responseCompressionMinBytes;
    /** 允许压缩的 Content-Type 白名单，JSON 数组；null/空 表示使用全局默认 */
    private String responseCompressionContentTypes;
    /** 创建时间 */
    private String createdAt;
    /** 最后更新时间 */
    private String updatedAt;
}
