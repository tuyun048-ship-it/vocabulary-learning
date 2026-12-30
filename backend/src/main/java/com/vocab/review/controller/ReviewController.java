package com.vocab.review.controller;

import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.review.application.ReviewService;
import com.vocab.review.dto.CompleteReviewTaskRequest;
import com.vocab.review.dto.ReviewPlanResponse;
import com.vocab.review.dto.ReviewTaskResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Validated
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/reviews/current")
    public ApiResponse<ReviewPlanResponse> getCurrentReviewPlan() {
        return ApiResponse.success(
                reviewService.getCurrentReviewPlan(LocalUserContext.LOCAL_USER_ID)
        );
    }

    @GetMapping("/reviews/{id}")
    public ApiResponse<ReviewPlanResponse> getReviewPlanDetail(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                reviewService.getReviewPlanDetail(LocalUserContext.LOCAL_USER_ID, id)
        );
    }

    @GetMapping("/reviews/{id}/tasks")
    public ApiResponse<List<ReviewTaskResponse>> getReviewTasks(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(
                reviewService.getReviewTasks(LocalUserContext.LOCAL_USER_ID, id)
        );
    }

    @PostMapping("/reviews/tasks/{id}/complete")
    public ApiResponse<ReviewTaskResponse> completeReviewTask(
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody CompleteReviewTaskRequest request
    ) {
        return ApiResponse.success(
                reviewService.completeReviewTask(
                        LocalUserContext.LOCAL_USER_ID,
                        id,
                        request.idempotencyKey()
                )
        );
    }

    @PostMapping("/reviews/rebuild")
    public ApiResponse<ReviewPlanResponse> rebuildReviewPlan() {
        return ApiResponse.success(
                reviewService.rebuildReviewPlan(LocalUserContext.LOCAL_USER_ID)
        );
    }
}
