package com.vocab.algorithm.domain;

import java.time.Instant;
import java.util.List;

public record MemoryInput(
        String userWordId,
        List<AttemptEvidence> attempts,
        List<LearningEventEvidence> events,
        String abilityType,
        Instant calculationTime
) {
}
