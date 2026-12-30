package com.vocab.question.dto;

import com.vocab.question.domain.QuestionAttemptStatus;

public record QuestionHistoryQuery(
        String sessionId,
        String questionId,
        String wordId,
        QuestionAttemptStatus status,
        int page,
        int size
) {

    public QuestionHistoryQuery {
        sessionId = normalize(sessionId);
        questionId = normalize(questionId);
        wordId = normalize(wordId);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
