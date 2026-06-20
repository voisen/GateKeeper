package com.voisen.gatekeeper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 路由后端实例实体，对应表 gateway_route_backend。
 */
@Data
@TableName("gateway_route_backend")
public class GatewayRouteBackend {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联路由 ID */
    private Long routeId;
    /** 后端服务 URI */
    private String uri;
    /** 权重，用于加权负载均衡 */
    private Integer weight;
    /** 是否启用，1 启用，0 禁用 */
    private Integer enabled;
    /** 排序序号 */
    private Integer sortOrder;
}
