package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.WordSense;

public record WordSenseResponse(
        String id,
        String wordId,
        String meaningZh,
        String partOfSpeech,
        Integer priority,
        boolean primary,
        Integer contentVersion
) {

    public static WordSenseResponse from(WordSense sense) {
        return new WordSenseResponse(
                sense.getId(),
                sense.getWordId(),
                sense.getMeaningZh(),
                sense.getPartOfSpeech(),
                sense.getPriority(),
                sense.isPrimary(),
                sense.getContentVersion()
        );
    }
}
