package com.voisen.gatekeeper.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.voisen.gatekeeper.dto.AdminLoginLogResponse;
import com.voisen.gatekeeper.entity.GatewayAdminLoginLog;
import com.voisen.gatekeeper.mapper.GatewayAdminLoginLogMapper;
import com.voisen.gatekeeper.service.IAdminLoginLogService;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

/**
 * 管理后台登录日志服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminLoginLogServiceImpl implements IAdminLoginLogService {

    private static final Logger LOGIN_LOG = LogManager.getLogger("GATEWAY_ADMIN_LOGIN");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GatewayAdminLoginLogMapper loginLogMapper;

    @Override
    public void recordSuccess(String username, String clientIp) {
        persist(username, true, null, clientIp);
        LOGIN_LOG.info("login success ip={} username={}", clientIp, username);
    }

    @Override
    public void recordFailure(String username, String reason, String clientIp) {
        persist(username, false, reason, clientIp);
        LOGIN_LOG.warn("login failed ip={} username={} reason={}", clientIp, safeUsername(username), reason);
    }


    private void cleanLoginLogs(){
        DateTime dateTime = DateUtil.offsetMonth(new Date(), -6);
        loginLogMapper.delete(Wrappers.lambdaQuery(GatewayAdminLoginLog.class)
                .lt(GatewayAdminLoginLog::getCreatedAt, dateTime));
    }

    @Override
    public List<AdminLoginLogResponse> listLogs(int page, int size, Boolean successFilter) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, size), 200);
        LambdaQueryWrapper<GatewayAdminLoginLog> wrapper = new LambdaQueryWrapper<GatewayAdminLoginLog>()
                .orderByDesc(GatewayAdminLoginLog::getId);
        if (successFilter != null) {
            wrapper.eq(GatewayAdminLoginLog::getSuccess, successFilter ? 1 : 0);
        }
        Page<GatewayAdminLoginLog> result = loginLogMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        return result.getRecords().stream().map(this::toResponse).toList();
    }

    private void persist(String username, boolean success, String reason, String clientIp) {
        cleanLoginLogs();
        GatewayAdminLoginLog log = new GatewayAdminLoginLog();
        log.setUsername(StringUtils.hasText(username) ? username.trim() : null);
        log.setSuccess(success ? 1 : 0);
        log.setReason(reason);
        log.setClientIp(clientIp);
        log.setCreatedAt(LocalDateTime.now().format(TIME_FORMAT));
        loginLogMapper.insert(log);
    }

    private AdminLoginLogResponse toResponse(GatewayAdminLoginLog log) {
        return AdminLoginLogResponse.builder()
                .id(log.getId())
                .username(log.getUsername())
                .success(log.getSuccess() != null && log.getSuccess() == 1)
                .reason(log.getReason())
                .clientIp(log.getClientIp())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private static String safeUsername(String username) {
        return StringUtils.hasText(username) ? username : "-";
    }
}
