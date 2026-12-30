package com.vocab.review.dto;

import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.review.domain.ReviewPlan;
import com.vocab.review.domain.ReviewPlanStatus;
import com.vocab.review.domain.ReviewPlanType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

public record ReviewPlanResponse(
        String id,
        String userId,
        String algorithmVersionId,
        String algorithmName,
        String algorithmVersion,
        ReviewPlanType planType,
        ReviewPlanStatus status,
        Instant generatedAt,
        Instant createdAt,
        Map<String, Object> planData,
        long taskCount,
        long pendingTaskCount,
        long completedTaskCount,
        Instant nextScheduledAt
) {

    public static ReviewPlanResponse from(
            ReviewPlan plan,
            AlgorithmVersion algorithmVersion,
            long taskCount,
            long pendingTaskCount,
            long completedTaskCount,
            LocalDateTime nextScheduledAt
    ) {
        return new ReviewPlanResponse(
                plan.getId(),
                plan.getUserId(),
                plan.getAlgorithmVersionId(),
                algorithmVersion == null ? null : algorithmVersion.getAlgorithmName(),
                algorithmVersion == null ? null : algorithmVersion.getVersion(),
                plan.getPlanType(),
                plan.getStatus(),
                toInstant(plan.getGeneratedAt()),
                toInstant(plan.getCreatedAt()),
                plan.getPlanData() == null ? Map.of() : plan.getPlanData(),
                taskCount,
                pendingTaskCount,
                completedTaskCount,
                toInstant(nextScheduledAt)
        );
    }

    private static Instant toInstant(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
