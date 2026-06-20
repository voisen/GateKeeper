package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 全局错误页配置实体，对应表 gateway_error_config。
 */
@Data
@TableName("gateway_error_config")
public class GatewayErrorConfig {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** HTTP 状态码、4xx/5xx 分类或业务错误码 */
    private String errorCode;
    /** 错误页跳转 URL */
    private String pageUrl;
}
