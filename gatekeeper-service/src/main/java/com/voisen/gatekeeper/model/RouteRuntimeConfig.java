package com.voisen.gatekeeper.model;

import com.voisen.gatekeeper.enums.AuthType;
import com.voisen.gatekeeper.enums.LoadBalanceMode;
import com.voisen.gatekeeper.enums.PathMatchType;
import com.voisen.gatekeeper.enums.ProtocolType;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class RouteRuntimeConfig {

    private Long id;
    private String routeId;
    private String pathPattern;
    private PathMatchType pathMatchType;
    private Integer sortOrder;
    private ProtocolType protocol;
    private Integer stripPrefix;
    private String rewritePathRegex;
    private String rewritePathReplacement;
    private LoadBalanceMode loadBalanceMode;
    private boolean sessionSticky;
    private boolean enabled;
    private boolean authEnabled;
    private AuthType authType;
    private String tokenHeader;
    private String tokenQueryParam;
    private String tokenCookie;
    private String upstreamAuthUrl;
    private String upstreamRpcAuthService;
    private String tokenRevokeAuthToken;
    private String loginUrl;
    private String returnUrlParam;
    private List<String> authExcludePaths;
    private List<String> authHostWhitelist;
    private List<String> forwardHeaderNames;
    private Map<String, String> customRequestHeaders;
    private boolean ignoreSslVerification;
    private Integer connectTimeoutMs;
    private Integer readTimeoutMs;
    private Integer sendTimeoutMs;
    private Long maxClientBodyBytes;
    private boolean responseCompressionEnabled;
    private Integer responseCompressionMinBytes;
    private List<String> responseCompressionContentTypes;
    private List<BackendNode> backends;

    @Data
    @Builder
    public static class BackendNode {
        private Long id;
        private String uri;
        private int weight;
        private boolean enabled;
    }
}
