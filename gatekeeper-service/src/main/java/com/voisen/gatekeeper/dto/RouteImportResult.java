package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 路由配置导入结果。
 */
@Data
@Builder
public class RouteImportResult {

    private int created;
    private int updated;
    private int skipped;
    private List<String> errors;
}
