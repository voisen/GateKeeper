package com.voisen.gatekeeper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.voisen.gatekeeper.entity.GatewayAdminUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GatewayAdminUserMapper extends BaseMapper<GatewayAdminUser> {
}
