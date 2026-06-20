package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 管理后台登录会话实体，对应表 gateway_admin_session。
 */
@Data
@TableName("gateway_admin_session")
public class GatewayAdminSession {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 会话 Token */
    private String token;
    /** 关联用户 ID */
    private Long userId;
    /** 登录时的客户端 IP */
    private String clientIp;
    /** 过期时间 */
    private String expireAt;
    /** 创建时间 */
    private String createdAt;
}
