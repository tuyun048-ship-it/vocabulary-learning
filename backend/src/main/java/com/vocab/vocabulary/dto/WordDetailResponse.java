package com.vocab.vocabulary.dto;

import com.vocab.vocabulary.domain.ExampleSentence;
import com.vocab.vocabulary.domain.Pronunciation;
import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.domain.WordForm;
import com.vocab.vocabulary.domain.WordImage;
import com.vocab.vocabulary.domain.WordSense;

import java.util.List;

public record WordDetailResponse(
        String id,
        String spelling,
        String phoneticUk,
        String phoneticUs,
        Integer difficultyLevel,
        String frequencyLevel,
        Integer contentVersion,
        String status,
        List<WordSenseResponse> senses,
        List<ExampleSentenceResponse> examples,
        List<PronunciationResponse> pronunciations,
        List<WordImageResponse> images,
        List<WordFormResponse> forms
) {

    public static WordDetailResponse from(
            Word word,
            List<WordSense> senses,
            List<ExampleSentence> examples,
            List<Pronunciation> pronunciations,
            List<WordImage> images,
            List<WordForm> forms
    ) {
        return new WordDetailResponse(
                word.getId(),
                word.getSpelling(),
                word.getPhoneticUk(),
                word.getPhoneticUs(),
                word.getDifficultyLevel() == null ? null : word.getDifficultyLevel().intValue(),
                word.getFrequencyLevel(),
                word.getContentVersion(),
                word.getStatus(),
                senses.stream().map(WordSenseResponse::from).toList(),
                examples.stream().map(ExampleSentenceResponse::from).toList(),
                pronunciations.stream().map(PronunciationResponse::from).toList(),
                images.stream().map(WordImageResponse::from).toList(),
                forms.stream().map(WordFormResponse::from).toList()
        );
    }
}
