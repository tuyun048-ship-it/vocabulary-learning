package com.vocab.algorithm.application;

import com.vocab.algorithm.dto.RecalculationResponse;
import com.vocab.learning.application.SessionCompletedEvent;
import com.vocab.review.application.ReviewService;
import com.vocab.review.dto.ReviewPlanResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 单元提交后执行算法计算和下一版复习计划生成。两者都在独立事务中进行，
 * 失败不会影响已完成的单元。
 */
@Component
public class SessionCompletedAlgorithmListener {

    private static final Logger log =
            LoggerFactory.getLogger(SessionCompletedAlgorithmListener.class);

    private final AlgorithmService algorithmService;
    private final ReviewService reviewService;

    public SessionCompletedAlgorithmListener(
            AlgorithmService algorithmService,
            ReviewService reviewService
    ) {
        this.algorithmService = algorithmService;
        this.reviewService = reviewService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSessionCompleted(SessionCompletedEvent event) {
        try {
            RecalculationResponse response =
                    algorithmService.recalculate(event.userId(), null, null);
            log.info(
                    "单元完成后自动算法计算完成 sessionId={}, algorithm={}, resultCount={}",
                    event.sessionId(),
                    response.algorithmName(),
                    response.resultCount()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "单元完成后自动算法计算失败，已完成单元和旧算法结果保留 sessionId={}",
                    event.sessionId(),
                    exception
            );
            return;
        }

        try {
            ReviewPlanResponse plan =
                    reviewService.generatePlanForSession(event.userId(), event.sessionType());
            log.info(
                    "单元完成后自动生成复习计划 planId={}, planType={}, taskCount={}",
                    plan.id(),
                    plan.planType(),
                    plan.taskCount()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "单元完成后复习计划生成失败，旧复习计划和已完成单元保留 sessionId={}",
                    event.sessionId(),
                    exception
            );
        }
    }
}
