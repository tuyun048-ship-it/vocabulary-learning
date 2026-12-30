package com.vocab.common.util;

import org.slf4j.MDC;

/**
 * 当前请求的链路标识。
 */
public final class TraceContext {

    public static final String MDC_KEY = "traceId";
    public static final String HEADER = "X-Trace-Id";

    private TraceContext() {
    }

    public static String currentTraceId() {
        String traceId = MDC.get(MDC_KEY);
        return traceId == null ? "-" : traceId;
    }
}
