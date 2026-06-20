package com.voisen.gatekeeper.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 管理端 API 统一响应包装。
 *
 * @param <T> 业务数据类型
 */
@Data
@Builder
public class ApiResult<T> {

    /** 业务状态码，0 表示成功，非 0 表示失败 */
    private int code;
    /** 提示信息 */
    private String message;
    /** 响应数据，失败时可为 null */
    private T data;

    /**
     * 构造成功响应。
     */
    public static <T> ApiResult<T> ok(T data) {
        return ApiResult.<T>builder().code(0).message("success").data(data).build();
    }

    /**
     * 构造失败响应，使用默认错误码 -1。
     */
    public static <T> ApiResult<T> fail(String message) {
        return ApiResult.<T>builder().code(-1).message(message).build();
    }

    /**
     * 构造失败响应，指定错误码。
     */
    public static <T> ApiResult<T> fail(int code, String message) {
        return ApiResult.<T>builder().code(code).message(message).build();
    }

    /**
     * 构造失败响应，附带部分业务数据。
     */
    public static <T> ApiResult<T> fail(int code, String message, T data) {
        return ApiResult.<T>builder().code(code).message(message).data(data).build();
    }
}
