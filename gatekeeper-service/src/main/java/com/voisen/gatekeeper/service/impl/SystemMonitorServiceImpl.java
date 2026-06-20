package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.config.GatewayMonitorProperties;
import com.voisen.gatekeeper.dto.DiskUsageInfo;
import com.voisen.gatekeeper.dto.MetricSample;
import com.voisen.gatekeeper.dto.SystemStatusResponse;
import com.voisen.gatekeeper.service.ISystemMonitorService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import oshi.SystemInfo;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.NetworkIF;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.lang.management.RuntimeMXBean;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 系统监控服务：后台单线程按固定间隔采集指标，与前端是否登录/连接 SSE 无关。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemMonitorServiceImpl implements ISystemMonitorService {

    private final GatewayMonitorProperties monitorProperties;
    private final ArrayDeque<MetricSample> metricHistory = new ArrayDeque<>();
    private final AtomicBoolean collecting = new AtomicBoolean(false);

    private volatile SystemStatusResponse latestStatus;
    private ScheduledExecutorService scheduler;

    private volatile SystemInfo systemInfo;
    private volatile long lastNetworkSampleTime = -1L;
    private volatile long lastBytesReceived = -1L;
    private volatile long lastBytesSent = -1L;

    @PostConstruct
    void startBackgroundCollector() {
        collectMetrics();
        long intervalMs = Math.max(500L, monitorProperties.getSampleInterval().toMillis());
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "gateway-metrics-collector");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(this::collectMetricsSafely, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        log.info("System metrics collector started, interval={}ms", intervalMs);
    }

    @PreDestroy
    void stopBackgroundCollector() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    @Override
    public SystemStatusResponse getStatus() {
        SystemStatusResponse snapshot = latestStatus;
        if (snapshot == null) {
            collectMetricsSafely();
            snapshot = latestStatus;
        }
        return snapshot == null ? emptyStatus() : snapshot;
    }

    private void collectMetricsSafely() {
        if (!collecting.compareAndSet(false, true)) {
            return;
        }
        try {
            collectMetrics();
        } catch (Exception ex) {
            log.warn("Failed to collect system metrics: {}", ex.getMessage());
        } finally {
            collecting.set(false);
        }
    }

    private void collectMetrics() {
        RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();

        double cpuUsage = resolveCpuUsage();
        int cpuCores = Runtime.getRuntime().availableProcessors();
        long[] systemMemory = resolveSystemMemory();
        List<DiskUsageInfo> disks = resolveDisks();
        double[] networkRates = resolveNetworkRates();

        SystemStatusResponse response = SystemStatusResponse.builder()
                .uptimeSeconds(runtimeBean.getUptime() / 1000)
                .startTimeMillis(runtimeBean.getStartTime())
                .cpuUsagePercent(cpuUsage)
                .cpuCores(cpuCores)
                .memoryUsedBytes(heap.getUsed())
                .memoryMaxBytes(heap.getMax())
                .systemMemoryTotalBytes(systemMemory[0])
                .systemMemoryFreeBytes(systemMemory[1])
                .networkInKbps(networkRates[0])
                .networkOutKbps(networkRates[1])
                .disks(disks)
                .metricsHistoryWindowSeconds(monitorProperties.getHistoryWindow().getSeconds())
                .osName(System.getProperty("os.name"))
                .osArch(System.getProperty("os.arch"))
                .jvmVersion(System.getProperty("java.version"))
                .build();

        recordMetricSample(response);
        response.setMetricsHistory(List.copyOf(metricHistory));
        latestStatus = response;
    }

    private SystemStatusResponse emptyStatus() {
        return SystemStatusResponse.builder()
                .metricsHistory(List.of())
                .metricsHistoryWindowSeconds(monitorProperties.getHistoryWindow().getSeconds())
                .build();
    }

    private synchronized void recordMetricSample(SystemStatusResponse status) {
        long now = System.currentTimeMillis();
        long historyWindowMs = monitorProperties.getHistoryWindow().toMillis();
        metricHistory.addLast(MetricSample.builder()
                .timestampMillis(now)
                .cpuUsagePercent(status.getCpuUsagePercent())
                .jvmMemoryPercent(calcPercent(status.getMemoryUsedBytes(), status.getMemoryMaxBytes()))
                .systemMemoryPercent(calcSystemMemoryPercent(status))
                .networkInKbps(status.getNetworkInKbps())
                .networkOutKbps(status.getNetworkOutKbps())
                .build());
        while (!metricHistory.isEmpty()
                && metricHistory.peekFirst().getTimestampMillis() < now - historyWindowMs) {
            metricHistory.pollFirst();
        }
    }

    private double calcSystemMemoryPercent(SystemStatusResponse status) {
        if (status.getSystemMemoryTotalBytes() <= 0 || status.getSystemMemoryFreeBytes() < 0) {
            return -1;
        }
        long used = status.getSystemMemoryTotalBytes() - status.getSystemMemoryFreeBytes();
        return calcPercent(used, status.getSystemMemoryTotalBytes());
    }

    private double calcPercent(long used, long total) {
        if (total <= 0 || used < 0) {
            return 0;
        }
        return Math.min(100.0, Math.round((used * 1000.0) / total) / 10.0);
    }

    private double resolveCpuUsage() {
        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOs) {
            double load = sunOs.getCpuLoad();
            if (load >= 0) {
                return Math.round(load * 1000.0) / 10.0;
            }
        }
        double systemLoad = osBean.getSystemLoadAverage();
        if (systemLoad >= 0 && osBean.getAvailableProcessors() > 0) {
            double normalized = (systemLoad / osBean.getAvailableProcessors()) * 100.0;
            return Math.min(100.0, Math.round(normalized * 10.0) / 10.0);
        }
        return -1;
    }

    private long[] resolveSystemMemory() {
        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOs) {
            long total = sunOs.getTotalMemorySize();
            long free = sunOs.getFreeMemorySize();
            if (total > 0 && free >= 0) {
                return new long[]{total, free};
            }
        }
        return new long[]{-1, -1};
    }

    private synchronized double[] resolveNetworkRates() {
        try {
            HardwareAbstractionLayer hal = hardware().getHardware();
            long now = System.currentTimeMillis();
            long totalRecv = 0L;
            long totalSent = 0L;
            for (NetworkIF network : hal.getNetworkIFs()) {
                if (shouldSkipNetworkInterface(network)) {
                    continue;
                }
                network.updateAttributes();
                totalRecv += network.getBytesRecv();
                totalSent += network.getBytesSent();
            }
            if (lastNetworkSampleTime <= 0 || totalRecv < 0 || totalSent < 0) {
                lastNetworkSampleTime = now;
                lastBytesReceived = totalRecv;
                lastBytesSent = totalSent;
                return new double[]{-1, -1};
            }
            double elapsedSeconds = (now - lastNetworkSampleTime) / 1000.0;
            if (elapsedSeconds <= 0) {
                return new double[]{-1, -1};
            }
            double inKbps = Math.max(0, (totalRecv - lastBytesReceived) * 8.0 / 1000.0 / elapsedSeconds);
            double outKbps = Math.max(0, (totalSent - lastBytesSent) * 8.0 / 1000.0 / elapsedSeconds);
            lastNetworkSampleTime = now;
            lastBytesReceived = totalRecv;
            lastBytesSent = totalSent;
            return new double[]{
                    Math.round(inKbps * 10.0) / 10.0,
                    Math.round(outKbps * 10.0) / 10.0
            };
        } catch (Exception ex) {
            return new double[]{-1, -1};
        }
    }

    private boolean shouldSkipNetworkInterface(NetworkIF network) {
        if (network == null) {
            return true;
        }
        String name = network.getName() == null ? "" : network.getName().toLowerCase();
        return name.startsWith("lo")
                || name.contains("loopback")
                || network.getMacaddr() == null
                || "00:00:00:00:00:00".equals(network.getMacaddr());
    }

    private SystemInfo hardware() {
        SystemInfo cached = systemInfo;
        if (cached == null) {
            cached = new SystemInfo();
            systemInfo = cached;
        }
        return cached;
    }

    private List<DiskUsageInfo> resolveDisks() {
        File[] roots = File.listRoots();
        List<DiskUsageInfo> disks = new ArrayList<>();
        if (roots != null) {
            for (File root : roots) {
                appendDiskIfPresent(disks, root);
            }
        }
        if (disks.isEmpty()) {
            appendDiskIfPresent(disks, new File(".").getAbsoluteFile());
        }
        disks.sort(Comparator.comparing(DiskUsageInfo::getMountPoint, String.CASE_INSENSITIVE_ORDER));
        return disks;
    }

    private void appendDiskIfPresent(List<DiskUsageInfo> disks, File root) {
        long total = root.getTotalSpace();
        if (total <= 0) {
            return;
        }
        String mountPoint = root.getAbsolutePath();
        disks.add(DiskUsageInfo.builder()
                .mountPoint(mountPoint)
                .label(formatDiskLabel(mountPoint))
                .totalBytes(total)
                .freeBytes(root.getUsableSpace())
                .build());
    }

    private String formatDiskLabel(String mountPoint) {
        if (mountPoint == null || mountPoint.isBlank()) {
            return "磁盘";
        }
        String normalized = mountPoint.replace('\\', '/');
        if (normalized.matches("[A-Za-z]:/?")) {
            return normalized.substring(0, 1).toUpperCase() + " 盘";
        }
        return mountPoint;
    }
}
