package com.vocab.algorithm.dto;

import java.time.Instant;

public record RecalculationResponse(
        String algorithmVersionId,
        String algorithmName,
        String version,
        boolean algorithmActive,
        int userWordCount,
        int abilityCount,
        int resultCount,
        Instant calculatedAt
) {
}
