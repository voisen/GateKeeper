package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.AdminLoginLogResponse;

import java.util.List;

/**
 * 管理后台登录日志服务。
 */
public interface IAdminLoginLogService {

    void recordSuccess(String username, String clientIp);

    void recordFailure(String username, String reason, String clientIp);

    List<AdminLoginLogResponse> listLogs(int page, int size, Boolean successFilter);
}
