package com.voisen.gatekeeper.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 错误页配置创建或更新请求。
 */
@Data
public class ErrorConfigRequest {

    /** HTTP 状态码或业务错误码 */
    @NotBlank
    private String errorCode;
    /** 错误页跳转 URL */
    @NotBlank
    private String pageUrl;
}
