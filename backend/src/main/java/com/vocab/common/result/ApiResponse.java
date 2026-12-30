package com.vocab.common.result;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.util.TraceContext;

/**
 * 统一 API 响应结构。
 */
public record ApiResponse<T>(String code, String message, T data, String traceId) {

    public static final String SUCCESS_CODE = "00000";
    public static final String SUCCESS_MESSAGE = "success";

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(SUCCESS_CODE, SUCCESS_MESSAGE, data, TraceContext.currentTraceId());
    }

    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(code, message, null, TraceContext.currentTraceId());
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode) {
        return failure(errorCode.getCode(), errorCode.getMessage());
    }
}
