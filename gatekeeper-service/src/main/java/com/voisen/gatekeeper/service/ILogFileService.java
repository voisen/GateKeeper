package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.LogFileInfo;
import org.springframework.core.io.Resource;

import java.util.List;

/**
 * 本地日志文件列表与下载服务。
 */
public interface ILogFileService {

    List<LogFileInfo> listLogFiles();

    Resource loadLogFile(String filename);
}
