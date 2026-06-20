package com.zc.gateway.gatewaytest.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Map;

@RestController
public class LoginController {


    @RequestMapping("/login")
    public ResponseEntity<?> login() {
        String html = "<h2>Login Page</h2>";
        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.TEXT_HTML)
                .body(html.getBytes(StandardCharsets.UTF_8));
    }

    @RequestMapping("/test")
    public ResponseEntity<?> test(HttpServletRequest request) throws IOException {
        // 构建 HTML 页面
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>请求信息</title>");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; margin: 20px; }");
        html.append("h1 { color: #333; }");
        html.append("table { border-collapse: collapse; width: 100%; }");
        html.append("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }");
        html.append("th { background-color: #f2f2f2; }");
        html.append("td { word-break: break-all; }");
        html.append("</style>");
        html.append("</head><body>");
        html.append("<h1>📋 请求详细信息</h1>");
        html.append("<table>");

        // ---------- 请求行 ----------
        html.append("<tr><th>请求方法</th><td>").append(escapeHtml(request.getMethod())).append("</td></tr>");

        String url = request.getRequestURL().toString();
        String queryString = request.getQueryString();
        if (queryString != null && !queryString.isEmpty()) {
            url += "?" + queryString;
        }
        html.append("<tr><th>请求 URL</th><td>").append(escapeHtml(url)).append("</td></tr>");

        html.append("<tr><th>协议</th><td>").append(escapeHtml(request.getProtocol())).append("</td></tr>");

        // ---------- 查询参数 ----------
        Map<String, String[]> paramMap = request.getParameterMap();
        if (!paramMap.isEmpty()) {
            html.append("<tr><th>查询参数</th><td>");
            html.append("<table style='width:100%;'>");
            for (Map.Entry<String, String[]> entry : paramMap.entrySet()) {
                String name = entry.getKey();
                for (String value : entry.getValue()) {
                    html.append("<tr><td>").append(escapeHtml(name)).append("</td>")
                            .append("<td>").append(escapeHtml(value)).append("</td></tr>");
                }
            }
            html.append("</table></td></tr>");
        } else {
            html.append("<tr><th>查询参数</th><td>（无）</td></tr>");
        }

        // ---------- 请求头 ----------
        Enumeration<String> headerNames = request.getHeaderNames();
        if (headerNames != null && headerNames.hasMoreElements()) {
            html.append("<tr><th>请求头</th><td>");
            html.append("<table style='width:100%;'>");
            while (headerNames.hasMoreElements()) {
                String name = headerNames.nextElement();
                Enumeration<String> values = request.getHeaders(name);
                while (values.hasMoreElements()) {
                    String value = values.nextElement();
                    html.append("<tr><td>").append(escapeHtml(name)).append("</td>")
                            .append("<td>").append(escapeHtml(value)).append("</td></tr>");
                }
            }
            html.append("</table></td></tr>");
        } else {
            html.append("<tr><th>请求头</th><td>（无）</td></tr>");
        }

        // ---------- 请求体（仅文本内容） ----------
        String body = extractRequestBody(request);
        html.append("<tr><th>请求体</th><td><pre>").append(escapeHtml(body)).append("</pre></td></tr>");

        // ---------- 其他元信息 ----------
        html.append("<tr><th>客户端地址</th><td>").append(escapeHtml(request.getRemoteAddr())).append("</td></tr>");
        html.append("<tr><th>客户端主机</th><td>").append(escapeHtml(request.getRemoteHost())).append("</td></tr>");
        html.append("<tr><th>客户端端口</th><td>").append(request.getRemotePort()).append("</td></tr>");
        html.append("<tr><th>服务器名称</th><td>").append(escapeHtml(request.getServerName())).append("</td></tr>");
        html.append("<tr><th>服务器端口</th><td>").append(request.getServerPort()).append("</td></tr>");
        html.append("<tr><th>Context Path</th><td>").append(escapeHtml(request.getContextPath())).append("</td></tr>");
        html.append("<tr><th>Servlet Path</th><td>").append(escapeHtml(request.getServletPath())).append("</td></tr>");
        html.append("<tr><th>Path Info</th><td>").append(escapeHtml(request.getPathInfo())).append("</td></tr>");

        html.append("</table>");
        html.append("</body></html>");

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html.toString());
    }

    /**
     * 从 HttpServletRequest 中提取请求体（文本形式）。
     * 注意：对于 application/x-www-form-urlencoded 格式，参数已被 getParameterMap() 消费，
     * 此处直接返回提示信息，避免重复读取流。
     */
    private String extractRequestBody(HttpServletRequest request) throws IOException {
        // 获取 Content-Type
        String contentType = request.getContentType();
        if (contentType == null) {
            contentType = "";
        }

        // 如果是表单提交（URL 编码），参数已在查询参数中显示，不再重复读取 body
        if (contentType.startsWith("application/x-www-form-urlencoded")) {
            return "(表单数据 - 请查看上方的“查询参数”)";
        }

        // 检查是否有内容长度
        long contentLength = request.getContentLengthLong();
        if (contentLength <= 0) {
            return "(空)";
        }

        // 尝试读取 body（适用于 text/plain, application/json, application/xml 等）
        try (BufferedReader reader = request.getReader()) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (IllegalStateException e) {
            // 流可能已被其他组件（如拦截器）读取，返回友好提示
            return "(无法读取请求体，可能已被容器或过滤器消费)";
        }
    }

    /**
     * 简单的 HTML 转义，防止 XSS。
     */
    private String escapeHtml(String input) {
        if (input == null) {
            return "null";
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;")
                .replace("/", "&#x2F;");
    }

}
