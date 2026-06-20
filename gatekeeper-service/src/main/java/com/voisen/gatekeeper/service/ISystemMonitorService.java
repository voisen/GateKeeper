package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.SystemStatusResponse;

/**
 * 系统监控服务接口，采集 CPU、内存、磁盘、网络等运行时指标。
 */
public interface ISystemMonitorService {

    /**
     * 获取当前系统状态快照（读取后台采集缓存，不触发新的采集）。
     */
    SystemStatusResponse getStatus();
}
