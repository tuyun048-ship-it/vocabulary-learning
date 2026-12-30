package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.ExampleSentence;

public record ExampleSentenceResponse(
        String id,
        String wordId,
        String senseId,
        String sentenceEn,
        String sentenceZh,
        Integer difficultyLevel,
        Integer contentVersion
) {

    public static ExampleSentenceResponse from(ExampleSentence example) {
        return new ExampleSentenceResponse(
                example.getId(),
                example.getWordId(),
                example.getSenseId(),
                example.getSentenceEn(),
                example.getSentenceZh(),
                example.getDifficultyLevel() == null ? null : example.getDifficultyLevel().intValue(),
                example.getContentVersion()
        );
    }
}
