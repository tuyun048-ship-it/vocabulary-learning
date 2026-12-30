package com.vocab.algorithm.domain;

import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.domain.QuestionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;

public record AttemptEvidence(
        String attemptId,
        String questionId,
        QuestionType questionType,
        String abilityType,
        Boolean isCorrect,
        BigDecimal completionRate,
        boolean evidenceEligible,
        QuestionAttemptStatus status,
        Instant submittedAt,
        Long activeDurationMs,
        String errorType
) {

    public static AttemptEvidence from(QuestionAttempt attempt) {
        return new AttemptEvidence(
                attempt.getId(),
                attempt.getQuestionId(),
                attempt.getQuestionType(),
                attempt.getTargetAbility() == null ? null : attempt.getTargetAbility().name(),
                attempt.getIsCorrect(),
                attempt.getCompletionRate(),
                Boolean.TRUE.equals(attempt.getEvidenceEligible()),
                attempt.getStatus(),
                attempt.getSubmittedAt() == null
                        ? null
                        : attempt.getSubmittedAt().toInstant(ZoneOffset.UTC),
                attempt.getActiveDurationMs(),
                attempt.getErrorType()
        );
    }

    public boolean isUsableFor(String targetAbility) {
        return status == QuestionAttemptStatus.SUBMITTED
                && evidenceEligible
                && isCorrect != null
                && targetAbility != null
                && targetAbility.equals(abilityType);
    }
}
