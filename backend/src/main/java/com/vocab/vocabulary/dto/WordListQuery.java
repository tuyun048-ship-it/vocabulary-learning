package com.vocab.vocabulary.dto;

public record WordListQuery(
        String keyword,
        String frequencyLevel,
        Integer difficultyLevel,
        int page,
        int size
) {

    public WordListQuery {
        keyword = normalize(keyword);
        frequencyLevel = normalize(frequencyLevel);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
