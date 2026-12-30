package com.vocab.question.controller;

import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.common.result.PageResponse;
import com.vocab.question.application.QuestionService;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.dto.QuestionAttemptResultResponse;
import com.vocab.question.dto.QuestionHistoryQuery;
import com.vocab.question.dto.QuestionResponse;
import com.vocab.question.dto.QuestionStartResponse;
import com.vocab.question.dto.StartQuestionRequest;
import com.vocab.question.dto.SubmitAnswerRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Validated
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping("/questions/next")
    public ApiResponse<QuestionResponse> getNextQuestion(
            @RequestParam(required = false) @Size(max = 36) String sessionId
    ) {
        return ApiResponse.success(
                questionService.getNextQuestion(LocalUserContext.LOCAL_USER_ID, sessionId)
        );
    }

    @GetMapping("/questions/{id}")
    public ApiResponse<QuestionResponse> getQuestionDetail(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(questionService.getQuestionDetail(id));
    }

    @PostMapping("/questions/{id}/start")
    public ApiResponse<QuestionStartResponse> startQuestion(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody StartQuestionRequest request
    ) {
        return ApiResponse.success(
                questionService.startQuestion(
                        LocalUserContext.LOCAL_USER_ID,
                        id,
                        request
                )
        );
    }

    @PostMapping("/questions/{id}/submit")
    public ApiResponse<QuestionAttemptResultResponse> submitAnswer(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody SubmitAnswerRequest request
    ) {
        return ApiResponse.success(
                questionService.submitAnswer(
                        LocalUserContext.LOCAL_USER_ID,
                        id,
                        request
                )
        );
    }

    @GetMapping("/attempts/{id}")
    public ApiResponse<QuestionAttemptResultResponse> getAttemptResult(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                questionService.getAttemptResult(LocalUserContext.LOCAL_USER_ID, id)
        );
    }

    @GetMapping("/attempts")
    public ApiResponse<PageResponse<QuestionAttemptResultResponse>> getQuestionHistory(
            @RequestParam(required = false) @Size(max = 36) String sessionId,
            @RequestParam(required = false) @Size(max = 36) String questionId,
            @RequestParam(required = false) @Size(max = 36) String wordId,
            @RequestParam(required = false) QuestionAttemptStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        QuestionHistoryQuery query = new QuestionHistoryQuery(
                sessionId,
                questionId,
                wordId,
                status,
                page,
                size
        );
        return ApiResponse.success(
                questionService.getQuestionHistory(LocalUserContext.LOCAL_USER_ID, query)
        );
    }
}
