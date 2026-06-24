package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SystemSettingsResponse {

    private String clientIpSourceMode;
    private List<String> clientIpHeaderNames;
    private String updatedAt;
}
