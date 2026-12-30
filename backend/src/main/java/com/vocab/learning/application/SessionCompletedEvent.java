package com.vocab.learning.application;

import com.vocab.learning.domain.SessionType;

/**
 * 学习单元完成后的领域事件，用于在业务事务提交后触发算法计算和复习计划生成。
 */
public record SessionCompletedEvent(String userId, String sessionId, SessionType sessionType) {
}
