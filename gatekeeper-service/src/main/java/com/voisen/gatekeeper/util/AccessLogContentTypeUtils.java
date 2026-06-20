package com.voisen.gatekeeper.util;

import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * 判断网关转发请求/响应是否应记录详细 body。
 */
public final class AccessLogContentTypeUtils {

    private AccessLogContentTypeUtils() {
    }

    public static boolean shouldLogRequestBody(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return false;
        }
        String lower = contentType.toLowerCase(Locale.ROOT);
        if (lower.startsWith(MediaType.MULTIPART_FORM_DATA_VALUE)) {
            return false;
        }
        return lower.startsWith(MediaType.APPLICATION_JSON_VALUE)
                || lower.startsWith("application/json")
                || lower.startsWith(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                || lower.startsWith("application/x-www-form-urlencoded");
    }

    public static boolean shouldLogResponseBody(String contentType, String contentDisposition, String contentEncoding) {
        if (isCompressedContentEncoding(contentEncoding)) {
            return false;
        }
        if (isDownload(contentType, contentDisposition)) {
            return false;
        }
        return shouldLogRequestBody(contentType);
    }

    /**
     * 响应体经 gzip / deflate / br 等压缩时，不应解码后写入访问日志。
     */
    public static boolean isCompressedContentEncoding(String contentEncoding) {
        if (!StringUtils.hasText(contentEncoding)) {
            return false;
        }
        for (String token : contentEncoding.split(",")) {
            String encoding = token.trim().toLowerCase(Locale.ROOT);
            if (!encoding.isEmpty() && !"identity".equals(encoding)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isDownload(String contentType, String contentDisposition) {
        if (StringUtils.hasText(contentDisposition)
                && contentDisposition.toLowerCase(Locale.ROOT).contains("attachment")) {
            return true;
        }
        if (!StringUtils.hasText(contentType)) {
            return false;
        }
        String lower = contentType.toLowerCase(Locale.ROOT);
        return lower.startsWith(MediaType.APPLICATION_OCTET_STREAM_VALUE)
                || lower.startsWith("application/zip")
                || lower.startsWith("application/pdf")
                || lower.startsWith("image/")
                || lower.startsWith("video/")
                || lower.startsWith("audio/")
                || lower.startsWith(MediaType.MULTIPART_FORM_DATA_VALUE);
    }
}
