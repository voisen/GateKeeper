package com.voisen.gatekeeper.support;

import com.voisen.gatekeeper.model.GatewayErrorPageContext;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 错误页文案，使用 HTTP 状态码对应的标准中文描述。
 */
public final class GatewayErrorMessages {

    private static final Map<Integer, Message> CLIENT_MESSAGES = Map.of(
            400, new Message("错误请求", "服务器无法理解该请求，请检查请求格式与参数。"),
            401, new Message("未授权", "访问此资源需要进行身份验证。"),
            403, new Message("禁止访问", "服务器拒绝执行此请求。"),
            404, new Message("未找到", "请求的资源不存在。"),
            405, new Message("方法不允许", "不支持当前 HTTP 请求方法。"),
            408, new Message("请求超时", "服务器等待请求超时。"),
            429, new Message("请求过多", "请求过于频繁，请稍后再试。")
    );

    private static final Map<Integer, Message> SERVER_MESSAGES = Map.of(
            500, new Message("内部服务器错误", "服务器内部发生错误，请稍后重试。"),
            502, new Message("错误网关", "服务器收到无效响应，请稍后重试。"),
            503, new Message("服务不可用", "服务器暂时无法处理请求，请稍后重试。"),
            504, new Message("网关超时", "服务器未能及时收到响应，请稍后重试。")
    );

    private GatewayErrorMessages() {
    }

    public static GatewayErrorPageContext buildContext(int statusCode, String requestPath) {
        boolean clientError = statusCode >= 400 && statusCode < 500;
        Message message = resolve(statusCode, clientError);
        return new GatewayErrorPageContext(
                statusCode,
                StringUtils.hasText(requestPath) ? requestPath.trim() : null,
                message.title(),
                message.message(),
                clientError ? "CLIENT" : "SERVER",
                clientError
        );
    }

    private static Message resolve(int statusCode, boolean clientError) {
        Message exact = clientError ? CLIENT_MESSAGES.get(statusCode) : SERVER_MESSAGES.get(statusCode);
        if (exact != null) {
            return exact;
        }
        if (clientError) {
            return new Message("客户端错误", "请求无法完成，请检查后重试。");
        }
        return new Message("服务器错误", "服务器处理请求时发生错误，请稍后重试。");
    }

    private record Message(String title, String message) {
    }
}
