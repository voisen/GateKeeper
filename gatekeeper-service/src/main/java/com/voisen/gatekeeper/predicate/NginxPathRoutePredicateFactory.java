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
 * nginx 风格前缀 / 精确路径匹配谓词。
 */
@Component
public class NginxPathRoutePredicateFactory extends AbstractRoutePredicateFactory<NginxPathRoutePredicateFactory.Config> {

    public NginxPathRoutePredicateFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("pattern", "matchType");
    }

    @Override
    public Predicate<ServerWebExchange> apply(Config config) {
        String pattern = config.getPattern();
        PathMatchType matchType = parseMatchType(config.getMatchType());
        return exchange -> {
            String path = exchange.getRequest().getURI().getRawPath();
            return PathPatternUtils.matches(path, pattern, matchType);
        };
    }

    private static PathMatchType parseMatchType(String value) {
        if (!StringUtils.hasText(value)) {
            return PathMatchType.PREFIX;
        }
        try {
            return PathMatchType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PathMatchType.PREFIX;
        }
    }

    public static class Config {
        private String pattern;
        private String matchType = PathMatchType.PREFIX.name();

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }

        public String getMatchType() {
            return matchType;
        }

        public void setMatchType(String matchType) {
            this.matchType = matchType;
        }
    }
}
