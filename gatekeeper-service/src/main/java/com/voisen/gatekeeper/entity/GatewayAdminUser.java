package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 管理后台用户实体，对应表 gateway_admin_user。
 */
@Data
@TableName("gateway_admin_user")
public class GatewayAdminUser {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户名 */
    private String username;
    /** 密码 HMAC 哈希值 */
    private String passwordHash;
    /** 密码 HMAC 使用的 salt（十六进制） */
    private String passwordSalt;
    /** 是否启用，1 启用，0 禁用 */
    private Integer enabled;
    /** 创建时间 */
    private String createdAt;
    /** 最后更新时间 */
    private String updatedAt;
}
