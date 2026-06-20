package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.model.GatewayErrorPageContext;
import com.voisen.gatekeeper.service.IGatewayErrorPageRenderer;
import com.voisen.gatekeeper.support.GatewayErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 基于模板的网关错误页渲染实现，由服务端注入状态码与文案。
 */
@Service
@RequiredArgsConstructor
public class GatewayErrorPageRendererImpl implements IGatewayErrorPageRenderer {

    private static final String CLIENT_TEMPLATE = "classpath:templates/error/4xx.html";
    private static final String SERVER_TEMPLATE = "classpath:templates/error/5xx.html";

    private final ResourceLoader resourceLoader;
    private final ConcurrentMap<String, String> templateCache = new ConcurrentHashMap<>();

    @Override
    public byte[] render(int statusCode, String requestPath) {
        return render(buildContext(statusCode, requestPath));
    }

    @Override
    public byte[] render(GatewayErrorPageContext context) {
        String template = loadTemplate(context.clientError());
        String html = template
                .replace("{{PAGE_TITLE}}", escapeHtml(context.title() + " " + context.statusCode()))
                .replace("{{STATUS_CODE}}", escapeHtml(String.valueOf(context.statusCode())))
                .replace("{{CATEGORY_LABEL}}", escapeHtml(context.categoryLabel()))
                .replace("{{TITLE}}", escapeHtml(context.title()))
                .replace("{{MESSAGE}}", escapeHtml(context.message()))
                .replace("{{REQUEST_PATH_BLOCK}}", buildRequestPathBlock(context.requestPath()));
        return html.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public GatewayErrorPageContext buildContext(int statusCode, String requestPath) {
        return GatewayErrorMessages.buildContext(statusCode, requestPath);
    }

    private String loadTemplate(boolean clientError) {
        String location = clientError ? CLIENT_TEMPLATE : SERVER_TEMPLATE;
        return templateCache.computeIfAbsent(location, this::readTemplate);
    }

    private String readTemplate(String location) {
        Resource resource = resourceLoader.getResource(location);
        try {
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load gateway error template: " + location, ex);
        }
    }

    private String buildRequestPathBlock(String requestPath) {
        if (!StringUtils.hasText(requestPath)) {
            return "";
        }
        return """
                <div class="path-box">
                  <div class="path-label">请求路径</div>
                  <div class="path-value">%s</div>
                </div>
                """.formatted(escapeHtml(requestPath.trim()));
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
