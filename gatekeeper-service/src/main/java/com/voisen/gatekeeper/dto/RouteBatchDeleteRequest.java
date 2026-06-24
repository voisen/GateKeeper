package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class RouteBatchDeleteRequest {

    @NotEmpty
    private List<String> routeIds;
}
