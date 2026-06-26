package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 可下载的本地日志文件信息。
 */
@Data
@Builder
public class LogFileInfo {

    private String name;
    private long sizeBytes;
    private String lastModified;
}
