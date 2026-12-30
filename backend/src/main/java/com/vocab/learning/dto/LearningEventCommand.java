package com.vocab.learning.dto;

import com.vocab.learning.domain.LearningEventType;

import java.util.Map;

public record LearningEventCommand(
        String userId,
        LearningEventType eventType,
        String sessionId,
        String sessionRunId,
        String wordId,
        Map<String, Object> eventData
) {

    public LearningEventCommand {
        userId = normalize(userId);
        sessionId = normalize(sessionId);
        sessionRunId = normalize(sessionRunId);
        wordId = normalize(wordId);
    }

    public LearningEventCommand withEventType(LearningEventType newEventType) {
        return new LearningEventCommand(
                userId,
                newEventType,
                sessionId,
                sessionRunId,
                wordId,
                eventData
        );
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
