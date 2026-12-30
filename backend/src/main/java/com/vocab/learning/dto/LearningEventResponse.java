package com.vocab.learning.dto;

import com.vocab.learning.domain.LearningEvent;
import com.vocab.learning.domain.LearningEventType;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

public record LearningEventResponse(
        String id,
        String userId,
        String sessionId,
        String sessionRunId,
        String wordId,
        LearningEventType eventType,
        Instant occurredAt,
        Map<String, Object> eventData,
        String validity,
        Instant createdAt
) {

    public static LearningEventResponse from(LearningEvent event) {
        return new LearningEventResponse(
                event.getId(),
                event.getUserId(),
                event.getSessionId(),
                event.getSessionRunId(),
                event.getWordId(),
                event.getEventType(),
                toInstant(event.getOccurredAt()),
                event.getEventData(),
                event.getValidity(),
                toInstant(event.getCreatedAt())
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
