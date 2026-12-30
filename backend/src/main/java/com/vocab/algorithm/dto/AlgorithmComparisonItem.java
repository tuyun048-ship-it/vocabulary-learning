package com.vocab.algorithm.dto;

import java.math.BigDecimal;

public record AlgorithmComparisonItem(
        String userWordId,
        String wordId,
        String wordSpelling,
        String abilityType,
        AlgorithmResultResponse resultA,
        AlgorithmResultResponse resultB,
        BigDecimal predictedRetentionDelta,
        BigDecimal halfLifeDelta,
        BigDecimal confidenceDelta
) {
}
