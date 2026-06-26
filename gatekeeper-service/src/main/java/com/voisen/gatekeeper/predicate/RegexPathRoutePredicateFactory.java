package com.voisen.gatekeeper.predicate;

import com.voisen.gatekeeper.enums.PathMatchType;
import com.voisen.gatekeeper.util.PathPatternUtils;
import org.springframework.cloud.gateway.handler.predicate.AbstractRoutePredicateFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import java.util.List;
import java.util.function.Predicate;

/**
 * nginx 风格正则路径匹配谓词（{@code ~} / {@code ~*}）。
 */
@Component
public class RegexPathRoutePredicateFactory extends AbstractRoutePredicateFactory<RegexPathRoutePredicateFactory.Config> {

    public RegexPathRoutePredicateFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("pattern", "ignoreCase");
    }

    @Override
    public Predicate<ServerWebExchange> apply(Config config) {
        String pattern = config.getPattern();
        boolean ignoreCase = Boolean.parseBoolean(config.getIgnoreCase());
        PathMatchType matchType = ignoreCase ? PathMatchType.REGEX_IGNORE_CASE : PathMatchType.REGEX;
        return exchange -> {
            String path = exchange.getRequest().getURI().getRawPath();
            return PathPatternUtils.matches(path, pattern, matchType);
        };
    }

    public static class Config {
        private String pattern;
        private String ignoreCase = "false";

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }

        public String getIgnoreCase() {
            return ignoreCase;
        }

        public void setIgnoreCase(String ignoreCase) {
            this.ignoreCase = ignoreCase;
        }
    }
}
