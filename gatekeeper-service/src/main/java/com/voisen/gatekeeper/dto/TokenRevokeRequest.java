package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TokenRevokeRequest {

    @NotBlank
    private String routeId;

    @NotBlank
    private String token;
}
