package com.vocab.learning.dto;

import com.vocab.learning.domain.SessionRun;
import com.vocab.learning.domain.SessionRunStatus;

import java.time.Instant;
import java.time.ZoneOffset;

public record SessionRunResponse(
        String id,
        int runNumber,
        SessionRunStatus status,
        Instant startedAt,
        Instant endedAt,
        String restartReason
) {

    public static SessionRunResponse from(SessionRun run) {
        return new SessionRunResponse(
                run.getId(),
                run.getRunNumber(),
                run.getStatus(),
                toInstant(run.getStartedAt()),
                toInstant(run.getEndedAt()),
                run.getRestartReason()
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
