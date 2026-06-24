package com.voisen.gatekeeper.util;

import com.voisen.gatekeeper.support.ClientIpResolver;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

/**
 * 静态桥接，供 Filter / 工具类访问 Spring 管理的 {@link ClientIpResolver}。
 */
@Component
public class ClientIpUtilsBridge {

    private static volatile ClientIpResolver resolver;

    public ClientIpUtilsBridge(ClientIpResolver resolver) {
        ClientIpUtilsBridge.resolver = resolver;
    }

    public static String resolve(ServerHttpRequest request) {
        ClientIpResolver target = resolver;
        if (target == null) {
            return ClientIpResolver.resolveRemote(request);
        }
        return target.resolve(request);
    }
}
