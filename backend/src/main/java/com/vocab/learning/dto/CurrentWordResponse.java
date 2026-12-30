package com.vocab.learning.dto;

import com.vocab.learning.domain.SessionWordStatus;
import com.vocab.vocabulary.dto.WordDetailResponse;

public record CurrentWordResponse(
        String sessionId,
        String sessionRunId,
        String sessionWordId,
        int sequenceNo,
        SessionWordStatus status,
        WordDetailResponse word
) {
}
