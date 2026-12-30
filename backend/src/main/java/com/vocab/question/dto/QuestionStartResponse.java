package com.vocab.question.dto;

import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;

import java.time.Instant;
import java.time.ZoneOffset;

public record QuestionStartResponse(
        String attemptId,
        String sessionId,
        String sessionRunId,
        String questionId,
        QuestionAttemptStatus status,
        Instant startedAt,
        QuestionResponse question
) {

    public static QuestionStartResponse from(QuestionAttempt attempt, Question question) {
        return new QuestionStartResponse(
                attempt.getId(),
                attempt.getSessionId(),
                attempt.getSessionRunId(),
                attempt.getQuestionId(),
                attempt.getStatus(),
                toInstant(attempt.getStartedAt()),
                QuestionResponse.from(question)
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
