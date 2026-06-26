package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 管理后台登录日志。
 */
@Data
@TableName("gateway_admin_login_log")
public class GatewayAdminLoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    /** 1 成功，0 失败 */
    private Integer success;
    private String reason;
    private String clientIp;
    private String createdAt;
}
