package com.vocab.learning.application;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;

/**
 * 请求引用的学习单元状态已经因超时或重新开始而变化，客户端需要重新获取当前单元。
 * 该异常在特定事务中不触发回滚，以便已经执行的超时重启能够提交。
 */
public class SessionRestartRequiredException extends BusinessException {

    public SessionRestartRequiredException(String message) {
        super(ErrorCode.LEARN_SESSION_RESTART_REQUIRED, message);
    }
}
