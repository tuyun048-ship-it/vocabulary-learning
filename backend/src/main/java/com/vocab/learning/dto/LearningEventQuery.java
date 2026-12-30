package com.vocab.learning.dto;

import com.vocab.learning.domain.LearningEventType;

public record LearningEventQuery(
        String sessionId,
        String sessionRunId,
        String wordId,
        LearningEventType eventType,
        int page,
        int size
) {

    public LearningEventQuery {
        sessionId = normalize(sessionId);
        sessionRunId = normalize(sessionRunId);
        wordId = normalize(wordId);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
