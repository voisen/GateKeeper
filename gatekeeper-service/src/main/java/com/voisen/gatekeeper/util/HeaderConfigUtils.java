package com.voisen.gatekeeper.util;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 请求头名称去重（忽略大小写，保留最后一次配置）。
 */
public final class HeaderConfigUtils {

    private HeaderConfigUtils() {
    }

    public static List<String> dedupeHeaderNames(List<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String name : names) {
            if (!StringUtils.hasText(name)) {
                continue;
            }
            String trimmed = name.trim();
            result.removeIf(existing -> existing.equalsIgnoreCase(trimmed));
            result.add(trimmed);
        }
        return result;
    }

    public static Map<String, String> dedupeCustomHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }
        Map<String, String> deduped = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (!StringUtils.hasText(entry.getKey())) {
                continue;
            }
            String key = entry.getKey().trim();
            deduped.keySet().removeIf(existing -> existing.equalsIgnoreCase(key));
            deduped.put(key, entry.getValue() == null ? "" : entry.getValue());
        }
        return deduped;
    }
}
