package com.vocab.review.dto;

import com.vocab.review.domain.ReviewTask;
import com.vocab.review.domain.ReviewTaskStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;

public record ReviewTaskResponse(
        String id,
        String planId,
        String userWordId,
        String wordId,
        String wordSpelling,
        String abilityType,
        Instant scheduledAt,
        BigDecimal priority,
        ReviewTaskStatus status,
        Instant createdAt
) {

    public static ReviewTaskResponse from(ReviewTask task, String wordSpelling) {
        return new ReviewTaskResponse(
                task.getId(),
                task.getPlanId(),
                task.getUserWordId(),
                task.getWordId(),
                wordSpelling,
                task.getAbilityType(),
                toInstant(task.getScheduledAt()),
                task.getPriority(),
                task.getStatus(),
                toInstant(task.getCreatedAt())
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
