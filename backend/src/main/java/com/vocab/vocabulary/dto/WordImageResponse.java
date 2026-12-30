package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.WordImage;

public record WordImageResponse(
        String id,
        String wordId,
        String imageUrl,
        String altText,
        Integer priority,
        Integer contentVersion
) {

    public static WordImageResponse from(WordImage image) {
        return new WordImageResponse(
                image.getId(),
                image.getWordId(),
                image.getImageUrl(),
                image.getAltText(),
                image.getPriority(),
                image.getContentVersion()
        );
    }
}
