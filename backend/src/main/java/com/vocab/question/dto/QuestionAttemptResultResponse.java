package com.vocab.question.dto;

import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.domain.QuestionType;
import com.vocab.question.domain.TargetAbility;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

public record QuestionAttemptResultResponse(
        String id,
        String sessionId,
        String sessionRunId,
        String sessionWordId,
        String questionId,
        String wordId,
        String senseId,
        QuestionType questionType,
        TargetAbility targetAbility,
        Integer difficultyLevel,
        Map<String, Object> answerContent,
        Map<String, Object> correctAnswer,
        Boolean isCorrect,
        String errorType,
        BigDecimal completionRate,
        Long activeDurationMs,
        QuestionAttemptStatus status,
        Boolean evidenceEligible,
        Boolean retryAvailable,
        Instant startedAt,
        Instant submittedAt,
        Instant createdAt
) {

    public static QuestionAttemptResultResponse from(QuestionAttempt attempt) {
        return from(attempt, false);
    }

    public static QuestionAttemptResultResponse from(
            QuestionAttempt attempt,
            boolean retryAvailable
    ) {
        boolean reveal = attempt.getStatus() == QuestionAttemptStatus.SUBMITTED;
        return new QuestionAttemptResultResponse(
                attempt.getId(),
                attempt.getSessionId(),
                attempt.getSessionRunId(),
                attempt.getSessionWordId(),
                attempt.getQuestionId(),
                attempt.getWordId(),
                attempt.getSenseId(),
                attempt.getQuestionType(),
                attempt.getTargetAbility(),
                attempt.getDifficultyLevel() == null
                        ? null
                        : attempt.getDifficultyLevel().intValue(),
                attempt.getAnswerContent(),
                reveal ? attempt.getCorrectAnswer() : null,
                attempt.getIsCorrect(),
                attempt.getErrorType(),
                attempt.getCompletionRate(),
                attempt.getActiveDurationMs(),
                attempt.getStatus(),
                attempt.getEvidenceEligible(),
                retryAvailable,
                toInstant(attempt.getStartedAt()),
                toInstant(attempt.getSubmittedAt()),
                toInstant(attempt.getCreatedAt())
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
