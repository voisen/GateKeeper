package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class SystemSettingsRequest {

    @NotBlank
    private String clientIpSourceMode;
    private List<String> clientIpHeaderNames;
}
