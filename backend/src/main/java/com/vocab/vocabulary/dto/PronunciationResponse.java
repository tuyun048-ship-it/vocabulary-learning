package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.Pronunciation;

public record PronunciationResponse(
        String id,
        String wordId,
        String accent,
        String audioUrl
) {

    public static PronunciationResponse from(Pronunciation pronunciation) {
        return new PronunciationResponse(
                pronunciation.getId(),
                pronunciation.getWordId(),
                pronunciation.getAccent(),
                pronunciation.getAudioUrl()
        );
    }
}
