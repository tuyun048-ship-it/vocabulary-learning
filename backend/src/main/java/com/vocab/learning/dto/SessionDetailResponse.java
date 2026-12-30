package com.vocab.learning.dto;

import com.vocab.learning.domain.SessionPhase;
import com.vocab.learning.domain.SessionStatus;
import com.vocab.learning.domain.SessionType;

import java.time.Instant;
import java.util.List;

public record SessionDetailResponse(
        String id,
        String userId,
        SessionType sessionType,
        SessionStatus status,
        SessionPhase phase,
        Instant startedAt,
        Instant endedAt,
        Instant lastActiveAt,
        int totalWords,
        int completedWords,
        double progressPercent,
        Integer currentSequenceNo,
        SessionRunResponse currentRun,
        List<SessionWordResponse> words
) {
}
