package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.domain.WordSense;

public record WordListItemResponse(
        String id,
        String spelling,
        String phoneticUk,
        String phoneticUs,
        Integer difficultyLevel,
        String frequencyLevel,
        String primaryMeaningZh,
        String primaryPartOfSpeech
) {

    public static WordListItemResponse from(Word word, WordSense primarySense) {
        return new WordListItemResponse(
                word.getId(),
                word.getSpelling(),
                word.getPhoneticUk(),
                word.getPhoneticUs(),
                toInteger(word.getDifficultyLevel()),
                word.getFrequencyLevel(),
                primarySense == null ? null : primarySense.getMeaningZh(),
                primarySense == null ? null : primarySense.getPartOfSpeech()
        );
    }

    private static Integer toInteger(Byte value) {
        return value == null ? null : value.intValue();
    }
}
