package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.dto.LogFileInfo;
import com.voisen.gatekeeper.service.ILogFileService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 读取 data/logs 目录下的本地日志文件。
 */
@Service
public class LogFileServiceImpl implements ILogFileService {

    private static final Path LOG_DIR = Paths.get("data", "logs").toAbsolutePath().normalize();
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public List<LogFileInfo> listLogFiles() {
        if (!Files.isDirectory(LOG_DIR)) {
            return List.of();
        }
        List<LogFileInfo> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(LOG_DIR)) {
            stream.filter(Files::isRegularFile)
                    .filter(this::isAllowedFile)
                    .sorted(Comparator.comparing(this::fileCreationTime).reversed())
                    .forEach(path -> files.add(toInfo(path)));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to list log files: " + e.getMessage());
        }
        return files;
    }

    private Instant fileCreationTime(Path path) {
        try {
            BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
            Instant created = attrs.creationTime().toInstant();
            if (created != null) {
                return created;
            }
        } catch (IOException ignored) {
            // fall through
        }
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException e) {
            return Instant.EPOCH;
        }
    }

    @Override
    public Resource loadLogFile(String filename) {
        Path file = resolveFile(filename);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Log file not found: " + filename);
        }
        return new FileSystemResource(file);
    }

    private LogFileInfo toInfo(Path path) {
        try {
            long size = Files.size(path);
            Instant created = fileCreationTime(path);
            String createdAt = LocalDateTime.ofInstant(created, ZoneId.systemDefault()).format(TIME_FORMAT);
            return LogFileInfo.builder()
                    .name(path.getFileName().toString())
                    .sizeBytes(size)
                    .lastModified(createdAt)
                    .build();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read log file metadata: " + path, e);
        }
    }

    private Path resolveFile(String filename) {
        if (!StringUtils.hasText(filename) || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new IllegalArgumentException("Invalid log file name");
        }
        Path file = LOG_DIR.resolve(filename).normalize();
        if (!file.startsWith(LOG_DIR)) {
            throw new IllegalArgumentException("Invalid log file path");
        }
        if (!isAllowedFile(file)) {
            throw new IllegalArgumentException("Log file not allowed: " + filename);
        }
        return file;
    }

    private boolean isAllowedFile(Path path) {
        String name = path.getFileName().toString();
        return name.endsWith(".log") || name.endsWith(".log.gz");
    }
}
