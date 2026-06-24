package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 网关全局系统设置（单例行 id=1）。
 */
@Data
@TableName("gateway_system_settings")
public class GatewaySystemSettings {

    @TableId(type = IdType.INPUT)
    private Long id;
    /** REMOTE 或 HEADER */
    private String clientIpSourceMode;
    /** HEADER 模式下的请求头名称列表，JSON 数组 */
    private String clientIpHeaderNames;
    private String updatedAt;
}
