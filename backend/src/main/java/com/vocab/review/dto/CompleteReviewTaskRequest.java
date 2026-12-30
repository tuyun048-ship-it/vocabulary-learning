package com.vocab.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompleteReviewTaskRequest(
        @NotBlank @Size(max = 128) String idempotencyKey
) {
}
