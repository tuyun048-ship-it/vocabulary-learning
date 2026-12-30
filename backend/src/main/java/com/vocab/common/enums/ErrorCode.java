package com.vocab.common.enums;

import org.springframework.http.HttpStatus;

/**
 * 第一版已使用的业务错误码，后续阶段继续扩展。
 */
public enum ErrorCode {

    COMMON_INVALID_PARAM("COMMON_INVALID_PARAM", "参数不合法", HttpStatus.BAD_REQUEST),
    COMMON_RESOURCE_NOT_FOUND("COMMON_RESOURCE_NOT_FOUND", "资源不存在", HttpStatus.NOT_FOUND),
    COMMON_DUPLICATE_REQUEST("COMMON_DUPLICATE_REQUEST", "重复请求", HttpStatus.CONFLICT),
    COMMON_STATE_CONFLICT("COMMON_STATE_CONFLICT", "状态冲突", HttpStatus.CONFLICT),
    COMMON_INTERNAL_ERROR("COMMON_INTERNAL_ERROR", "系统内部错误", HttpStatus.INTERNAL_SERVER_ERROR),

    DATA_VERSION_CONFLICT("DATA_VERSION_CONFLICT", "数据版本冲突", HttpStatus.CONFLICT),

    WORD_NOT_FOUND("WORD_NOT_FOUND", "单词不存在", HttpStatus.NOT_FOUND),
    WORD_SENSE_NOT_FOUND("WORD_SENSE_NOT_FOUND", "词义不存在", HttpStatus.NOT_FOUND),
    WORD_CONTENT_INVALID("WORD_CONTENT_INVALID", "单词内容不合法", HttpStatus.BAD_REQUEST),

    LEARN_SESSION_NOT_FOUND("LEARN_SESSION_NOT_FOUND", "学习单元不存在", HttpStatus.NOT_FOUND),
    LEARN_SESSION_ALREADY_FINISHED("LEARN_SESSION_ALREADY_FINISHED", "单元已经完成", HttpStatus.CONFLICT),
    LEARN_SESSION_INVALID_STATE("LEARN_SESSION_INVALID_STATE", "单元状态不允许操作", HttpStatus.CONFLICT),
    LEARN_SESSION_RESTART_REQUIRED("LEARN_SESSION_RESTART_REQUIRED", "需要重新开始单元", HttpStatus.CONFLICT),
    LEARN_SESSION_ALREADY_ACTIVE("LEARN_SESSION_ALREADY_ACTIVE", "已有进行中的单元", HttpStatus.CONFLICT),
    LEARN_WORD_NOT_CURRENT("LEARN_WORD_NOT_CURRENT", "不是当前单词", HttpStatus.UNPROCESSABLE_CONTENT),
    LEARN_WORD_NOT_COMPLETED("LEARN_WORD_NOT_COMPLETED", "单词尚未完成", HttpStatus.UNPROCESSABLE_CONTENT),

    QUESTION_NOT_FOUND("QUESTION_NOT_FOUND", "题目不存在", HttpStatus.NOT_FOUND),
    QUESTION_INVALID("QUESTION_INVALID", "题目配置错误", HttpStatus.UNPROCESSABLE_CONTENT),
    QUESTION_ALREADY_SUBMITTED("QUESTION_ALREADY_SUBMITTED", "已经提交答案", HttpStatus.CONFLICT),
    QUESTION_ATTEMPT_NOT_FOUND("QUESTION_ATTEMPT_NOT_FOUND", "答题记录不存在", HttpStatus.NOT_FOUND),
    QUESTION_ANSWER_INVALID("QUESTION_ANSWER_INVALID", "答案格式错误", HttpStatus.UNPROCESSABLE_CONTENT),
    QUESTION_NOT_AVAILABLE("QUESTION_NOT_AVAILABLE", "当前题目不可作答", HttpStatus.CONFLICT),

    ALGORITHM_NOT_FOUND("ALGORITHM_NOT_FOUND", "算法不存在", HttpStatus.NOT_FOUND),
    ALGORITHM_VERSION_INVALID("ALGORITHM_VERSION_INVALID", "算法版本不合法", HttpStatus.UNPROCESSABLE_CONTENT),
    ALGORITHM_CALCULATION_FAILED("ALGORITHM_CALCULATION_FAILED", "算法计算失败", HttpStatus.INTERNAL_SERVER_ERROR),
    ALGORITHM_SWITCH_FAILED("ALGORITHM_SWITCH_FAILED", "算法切换失败", HttpStatus.CONFLICT),
    ALGORITHM_RESULT_NOT_FOUND("ALGORITHM_RESULT_NOT_FOUND", "算法结果不存在", HttpStatus.NOT_FOUND),

    REVIEW_PLAN_NOT_FOUND("REVIEW_PLAN_NOT_FOUND", "复习计划不存在", HttpStatus.NOT_FOUND),
    REVIEW_TASK_NOT_FOUND("REVIEW_TASK_NOT_FOUND", "复习任务不存在", HttpStatus.NOT_FOUND),
    REVIEW_TASK_ALREADY_COMPLETED("REVIEW_TASK_ALREADY_COMPLETED", "复习任务已完成", HttpStatus.CONFLICT),
    REVIEW_PLAN_GENERATION_FAILED("REVIEW_PLAN_GENERATION_FAILED", "复习计划生成失败", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
