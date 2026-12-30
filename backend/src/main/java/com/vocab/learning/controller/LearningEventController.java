package com.vocab.learning.controller;

import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.common.result.PageResponse;
import com.vocab.learning.application.LearningEventService;
import com.vocab.learning.domain.LearningEventType;
import com.vocab.learning.dto.LearningEventCommand;
import com.vocab.learning.dto.LearningEventQuery;
import com.vocab.learning.dto.LearningEventResponse;
import com.vocab.learning.dto.RecordLearningEventRequest;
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
@RequestMapping("/api/v1/events")
@Validated
public class LearningEventController {

    private final LearningEventService learningEventService;

    public LearningEventController(LearningEventService learningEventService) {
        this.learningEventService = learningEventService;
    }

    @PostMapping
    public ApiResponse<LearningEventResponse> recordEvent(
            @Valid @RequestBody RecordLearningEventRequest request
    ) {
        LearningEventCommand command = new LearningEventCommand(
                LocalUserContext.LOCAL_USER_ID,
                request.eventType(),
                request.sessionId(),
                request.sessionRunId(),
                request.wordId(),
                request.eventData()
        );
        return ApiResponse.success(learningEventService.recordEvent(command));
    }

    @GetMapping
    public ApiResponse<PageResponse<LearningEventResponse>> getLearningEvents(
            @RequestParam(required = false) @Size(max = 36) String sessionId,
            @RequestParam(required = false) @Size(max = 36) String sessionRunId,
            @RequestParam(required = false) @Size(max = 36) String wordId,
            @RequestParam(required = false) LearningEventType eventType,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        LearningEventQuery query = new LearningEventQuery(
                sessionId,
                sessionRunId,
                wordId,
                eventType,
                page,
                size
        );
        return ApiResponse.success(
                learningEventService.getLearningEvents(LocalUserContext.LOCAL_USER_ID, query)
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<LearningEventResponse> getLearningEvent(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                learningEventService.getLearningEvent(LocalUserContext.LOCAL_USER_ID, id)
        );
    }
}
