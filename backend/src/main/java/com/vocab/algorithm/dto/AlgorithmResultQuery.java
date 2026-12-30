package com.vocab.algorithm.dto;

public record AlgorithmResultQuery(
        String algorithmVersionId,
        String userWordId,
        String abilityType,
        int page,
        int size
) {

    public AlgorithmResultQuery {
        algorithmVersionId = normalize(algorithmVersionId);
        userWordId = normalize(userWordId);
        abilityType = normalize(abilityType);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
