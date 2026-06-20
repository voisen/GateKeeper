package com.voisen.gatekeeper.util;

import org.springframework.util.AntPathMatcher;

import java.util.List;

public final class PathMatcherUtils {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private PathMatcherUtils() {
    }

    public static boolean matchesAny(String path, List<String> patterns) {
        if (patterns == null || patterns.isEmpty()) {
            return false;
        }
        for (String pattern : patterns) {
            if (pattern != null && MATCHER.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }
}
