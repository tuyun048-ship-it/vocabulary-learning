package com.vocab.vocabulary.controller;

import com.vocab.common.result.ApiResponse;
import com.vocab.common.result.PageResponse;
import com.vocab.vocabulary.application.VocabularyService;
import com.vocab.vocabulary.dto.ExampleSentenceResponse;
import com.vocab.vocabulary.dto.PronunciationResponse;
import com.vocab.vocabulary.dto.WordDetailResponse;
import com.vocab.vocabulary.dto.WordImageResponse;
import com.vocab.vocabulary.dto.WordListItemResponse;
import com.vocab.vocabulary.dto.WordListQuery;
import com.vocab.vocabulary.dto.WordSenseResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/words")
@Validated
public class WordController {

    private final VocabularyService vocabularyService;

    public WordController(VocabularyService vocabularyService) {
        this.vocabularyService = vocabularyService;
    }

    @GetMapping
    public ApiResponse<PageResponse<WordListItemResponse>> getWordList(
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(required = false) @Size(max = 30) String frequencyLevel,
            @RequestParam(required = false) @Min(1) @Max(10) Integer difficultyLevel,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        WordListQuery query = new WordListQuery(
                keyword,
                frequencyLevel,
                difficultyLevel,
                page,
                size
        );
        return ApiResponse.success(vocabularyService.getWordList(query));
    }

    @GetMapping("/{id}")
    public ApiResponse<WordDetailResponse> getWordDetail(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(vocabularyService.getWordDetail(id));
    }

    @GetMapping("/{id}/senses")
    public ApiResponse<List<WordSenseResponse>> getWordSenses(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(vocabularyService.getWordSenses(id));
    }

    @GetMapping("/{id}/examples")
    public ApiResponse<List<ExampleSentenceResponse>> getExampleSentences(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(vocabularyService.getExampleSentences(id));
    }

    @GetMapping("/{id}/pronunciation")
    public ApiResponse<List<PronunciationResponse>> getPronunciation(
            @PathVariable @Size(max = 36) String id,
            @RequestParam(required = false) @Size(max = 10) String accent
    ) {
        return ApiResponse.success(vocabularyService.getPronunciation(id, accent));
    }

    @GetMapping("/{id}/image")
    public ApiResponse<List<WordImageResponse>> getWordImage(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(vocabularyService.getWordImage(id));
    }
}
