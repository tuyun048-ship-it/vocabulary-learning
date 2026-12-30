package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.WordForm;

public record WordFormResponse(
        String id,
        String wordId,
        String form,
        String formType
) {

    public static WordFormResponse from(WordForm wordForm) {
        return new WordFormResponse(
                wordForm.getId(),
                wordForm.getWordId(),
                wordForm.getForm(),
                wordForm.getFormType()
        );
    }
}
