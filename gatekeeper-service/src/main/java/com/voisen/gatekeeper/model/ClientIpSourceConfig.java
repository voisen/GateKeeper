package com.voisen.gatekeeper.model;

import com.voisen.gatekeeper.enums.ClientIpSourceMode;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 运行时客户端 IP 解析配置。
 */
@Data
@Builder
public class ClientIpSourceConfig {

    private ClientIpSourceMode mode;
    private List<String> headerNames;

    public static ClientIpSourceConfig remoteDefault() {
        return ClientIpSourceConfig.builder()
                .mode(ClientIpSourceMode.REMOTE)
                .headerNames(List.of())
                .build();
    }
}
