package com.vocab.learning.dto;

import com.vocab.learning.domain.SessionStatus;
import com.vocab.learning.domain.SessionType;

public record SessionProgressResponse(
        String sessionId,
        String sessionRunId,
        SessionType sessionType,
        SessionStatus status,
        int totalWords,
        int completedWords,
        double progressPercent,
        Integer currentSequenceNo
) {
}
