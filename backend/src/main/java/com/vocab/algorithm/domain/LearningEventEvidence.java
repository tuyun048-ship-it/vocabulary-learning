package com.vocab.algorithm.domain;

import com.vocab.learning.domain.LearningEvent;
import com.vocab.learning.domain.LearningEventType;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

public record LearningEventEvidence(
        String eventId,
        LearningEventType eventType,
        Instant occurredAt,
        Map<String, Object> eventData
) {

    public static LearningEventEvidence from(LearningEvent event) {
        return new LearningEventEvidence(
                event.getId(),
                event.getEventType(),
                event.getOccurredAt() == null
                        ? null
                        : event.getOccurredAt().toInstant(ZoneOffset.UTC),
                event.getEventData()
        );
    }
}
