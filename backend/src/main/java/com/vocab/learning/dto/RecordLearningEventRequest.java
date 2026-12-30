package com.vocab.learning.dto;

import com.vocab.learning.domain.LearningEventType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record RecordLearningEventRequest(
        @NotNull LearningEventType eventType,
        @Size(max = 36) String sessionId,
        @Size(max = 36) String sessionRunId,
        @Size(max = 36) String wordId,
        Map<String, Object> eventData
) {
}
