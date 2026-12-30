package com.vocab.algorithm.dto;

import java.util.List;

public record AlgorithmComparisonResponse(
        AlgorithmVersionResponse versionA,
        AlgorithmVersionResponse versionB,
        int totalItems,
        List<AlgorithmComparisonItem> items
) {
}
