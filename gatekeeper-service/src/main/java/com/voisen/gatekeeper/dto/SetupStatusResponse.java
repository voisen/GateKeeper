package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 管理后台初始化状态响应。
 */
@Data
@Builder
public class SetupStatusResponse {

    /** 是否仍需执行首次初始化 */
    private boolean setupRequired;
}
