package com.vocab.learning.dto;

import com.vocab.learning.domain.SessionWord;
import com.vocab.learning.domain.SessionWordStatus;
import com.vocab.vocabulary.dto.WordListItemResponse;

import java.time.Instant;
import java.time.ZoneOffset;

public record SessionWordResponse(
        String id,
        int sequenceNo,
        SessionWordStatus status,
        Instant startedAt,
        Instant completedAt,
        WordListItemResponse word
) {

    public static SessionWordResponse from(SessionWord sessionWord, WordListItemResponse word) {
        return new SessionWordResponse(
                sessionWord.getId(),
                sessionWord.getSequenceNo(),
                sessionWord.getStatus(),
                toInstant(sessionWord.getStartedAt()),
                toInstant(sessionWord.getCompletedAt()),
                word
        );
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
