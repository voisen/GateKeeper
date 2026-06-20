package com.voisen.gatekeeper.util;

import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;

/**
 * 网关响应 gzip 压缩辅助。
 */
public final class ResponseCompressionUtils {

    private ResponseCompressionUtils() {
    }

    public static boolean acceptsGzip(String acceptEncoding) {
        if (!StringUtils.hasText(acceptEncoding)) {
            return false;
        }
        for (String token : acceptEncoding.split(",")) {
            String encoding = token.trim().toLowerCase(Locale.ROOT);
            if ("gzip".equals(encoding) || encoding.startsWith("gzip;")) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasRangeRequest(String rangeHeader) {
        return StringUtils.hasText(rangeHeader);
    }

    /**
     * 仅对白名单 Content-Type 且非下载/分段响应启用压缩。
     */
    public static boolean shouldCompressResponse(String contentType,
                                                 String contentDisposition,
                                                 List<String> allowedContentTypes) {
        if (AccessLogContentTypeUtils.isDownload(contentType, contentDisposition)) {
            return false;
        }
        return isAllowedCompressContentType(contentType, allowedContentTypes);
    }

    /**
     * 判断 Content-Type 是否命中允许压缩的前缀白名单。
     */
    public static boolean isAllowedCompressContentType(String contentType, List<String> allowedContentTypes) {
        if (!StringUtils.hasText(contentType) || allowedContentTypes == null || allowedContentTypes.isEmpty()) {
            return false;
        }
        String lower = stripContentTypeParams(contentType);
        for (String allowed : allowedContentTypes) {
            if (!StringUtils.hasText(allowed)) {
                continue;
            }
            String prefix = allowed.trim().toLowerCase(Locale.ROOT);
            if (lower.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] gzip(byte[] content) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(content.length);
        try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
            gzip.write(content);
        }
        return output.toByteArray();
    }

    public static void appendVaryAcceptEncoding(HttpHeaders headers) {
        String existing = headers.getFirst(HttpHeaders.VARY);
        if (!StringUtils.hasText(existing)) {
            headers.set(HttpHeaders.VARY, HttpHeaders.ACCEPT_ENCODING);
            return;
        }
        if (existing.toLowerCase(Locale.ROOT).contains("accept-encoding")) {
            return;
        }
        headers.set(HttpHeaders.VARY, existing + ", " + HttpHeaders.ACCEPT_ENCODING);
    }

    private static String stripContentTypeParams(String contentType) {
        int semicolon = contentType.indexOf(';');
        String base = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }
}
