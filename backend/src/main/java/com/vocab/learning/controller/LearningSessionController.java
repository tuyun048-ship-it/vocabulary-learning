package com.vocab.learning.controller;

import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.learning.application.LearningSessionService;
import com.vocab.learning.dto.CompleteWordRequest;
import com.vocab.learning.dto.CurrentWordResponse;
import com.vocab.learning.dto.IdempotentRequest;
import com.vocab.learning.dto.RestartSessionRequest;
import com.vocab.learning.dto.SessionDetailResponse;
import com.vocab.learning.dto.SessionProgressResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learning")
@Validated
public class LearningSessionController {

    private final LearningSessionService learningSessionService;

    public LearningSessionController(LearningSessionService learningSessionService) {
        this.learningSessionService = learningSessionService;
    }

    @PostMapping("/first-session")
    public ApiResponse<SessionDetailResponse> startFirstLearning() {
        return ApiResponse.success(
                learningSessionService.startFirstLearning(LocalUserContext.LOCAL_USER_ID)
        );
    }

    @PostMapping("/review-session")
    public ApiResponse<SessionDetailResponse> startReviewSession() {
        return ApiResponse.success(
                learningSessionService.startReviewSession(LocalUserContext.LOCAL_USER_ID)
        );
    }

    @GetMapping("/current")
    public ApiResponse<SessionDetailResponse> getCurrentSession() {
        return ApiResponse.success(
                learningSessionService.getCurrentSession(LocalUserContext.LOCAL_USER_ID)
        );
    }

    @GetMapping("/sessions/{id}")
    public ApiResponse<SessionDetailResponse> getSessionDetail(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(learningSessionService.getSessionDetail(id));
    }

    @PostMapping("/sessions/{id}/remedial")
    public ApiResponse<SessionDetailResponse> startRemedial(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                learningSessionService.startRemedial(
                        LocalUserContext.LOCAL_USER_ID,
                        id
                )
        );
    }

    @GetMapping("/sessions/{id}/progress")
    public ApiResponse<SessionProgressResponse> getSessionProgress(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(learningSessionService.getSessionProgress(id));
    }

    @GetMapping("/sessions/{id}/current-word")
    public ApiResponse<CurrentWordResponse> getCurrentSessionWord(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(learningSessionService.getCurrentSessionWord(id));
    }

    @PostMapping("/sessions/{id}/complete-word")
    public ApiResponse<SessionProgressResponse> completeCurrentWord(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody CompleteWordRequest request
    ) {
        return ApiResponse.success(
                learningSessionService.completeCurrentWord(id, request.wordId())
        );
    }

    @PostMapping("/sessions/{id}/complete")
    public ApiResponse<SessionDetailResponse> completeSession(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody IdempotentRequest request
    ) {
        return ApiResponse.success(
                learningSessionService.completeSession(id, request.idempotencyKey())
        );
    }

    @PostMapping("/sessions/{id}/exit")
    public ApiResponse<SessionDetailResponse> exitSession(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody IdempotentRequest request
    ) {
        return ApiResponse.success(
                learningSessionService.exitSession(id, request.idempotencyKey())
        );
    }

    @PostMapping("/sessions/{id}/restart")
    public ApiResponse<SessionDetailResponse> restartSession(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody RestartSessionRequest request
    ) {
        return ApiResponse.success(
                learningSessionService.restartSession(
                        id,
                        request.idempotencyKey(),
                        request.reason()
                )
        );
    }

    @PostMapping("/sessions/{id}/pause")
    public ApiResponse<SessionDetailResponse> pauseSession(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                learningSessionService.pauseSession(
                        LocalUserContext.LOCAL_USER_ID,
                        id
                )
        );
    }

    @PostMapping("/sessions/{id}/resume")
    public ApiResponse<SessionDetailResponse> resumeSession(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                learningSessionService.resumeSession(
                        LocalUserContext.LOCAL_USER_ID,
                        id
                )
        );
    }
}
