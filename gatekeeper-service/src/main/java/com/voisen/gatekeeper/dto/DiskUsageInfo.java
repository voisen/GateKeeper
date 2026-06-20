package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 磁盘使用情况信息。
 */
@Data
@Builder
public class DiskUsageInfo {

    /** 挂载点或盘符，如 C:\、/ */
    private String mountPoint;
    /** 展示名称 */
    private String label;
    /** 总容量（字节） */
    private long totalBytes;
    /** 可用容量（字节） */
    private long freeBytes;
}
