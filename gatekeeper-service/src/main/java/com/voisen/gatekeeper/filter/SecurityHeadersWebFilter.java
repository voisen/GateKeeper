package com.voisen.gatekeeper.filter;

import com.voisen.gatekeeper.constant.GatewayConstants;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * 全局安全响应头过滤器，为所有 HTTP 响应添加安全相关头。
 * 在请求处理开始前设置默认安全头，应用层可以覆盖。
 *
 * HSTS 头仅在当前请求为 HTTPS 时发送，避免纯 HTTP 模式下
 * 浏览器强制升级 HTTPS 导致无法访问。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class SecurityHeadersWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpHeaders headers = exchange.getResponse().getHeaders();
        if (!exchange.getRequest().getURI().getPath().startsWith(GatewayConstants.ADMIN_PATH_PREFIX)){
            return chain.filter(exchange);
        }
        boolean isSecure = isHttpsRequest(exchange);
        // HSTS: 仅当当前请求是 HTTPS 时发送
        if (isSecure && headers.get("Strict-Transport-Security") == null) {
            headers.set("Strict-Transport-Security", "max-age=36000; includeSubDomains");
        }

        // 禁止 MIME 类型嗅探
        if (headers.get("X-Content-Type-Options") == null) {
            headers.set("X-Content-Type-Options", "nosniff");
        }

        // 防止被嵌入 iframe（点击劫持防护）
//        if (headers.get("X-Frame-Options") == null) {
//            headers.set("X-Frame-Options", "DENY");
//        }

        // 禁用浏览器 XSS 过滤器
        if (headers.get("X-XSS-Protection") == null) {
            headers.set("X-XSS-Protection", "0");
        }

        // 引用策略：仅同源
        if (headers.get("Referrer-Policy") == null) {
            headers.set("Referrer-Policy", "same-origin");
        }

        // Content-Security-Policy: 限制资源加载来源
        if (headers.get("Content-Security-Policy") == null) {
            headers.set("Content-Security-Policy",
                    "default-src 'self'; " +
                    "script-src 'self' 'unsafe-inline'; " +
                    "style-src 'self' 'unsafe-inline'; " +
                    "img-src 'self' data:; " +
                    "font-src 'self' data:; " +
                    "connect-src 'self'; " +
                    "frame-ancestors 'none'");
        }

        return chain.filter(exchange);
    }

    private static boolean isHttpsRequest(ServerWebExchange exchange) {
        String scheme = exchange.getRequest().getURI().getScheme();
        if ("https".equalsIgnoreCase(scheme)) {
            return true;
        }
        // 检查反向代理转发的协议头
        String forwardedProto = exchange.getRequest().getHeaders()
                .getFirst("X-Forwarded-Proto");
        return "https".equalsIgnoreCase(forwardedProto);
    }
}
