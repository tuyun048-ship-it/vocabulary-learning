package com.vocab.question.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record SubmitAnswerRequest(
        @NotBlank @Size(max = 36) String sessionId,
        @NotBlank @Size(max = 36) String sessionRunId,
        @NotNull Map<String, Object> answer,
        @Min(0) Long activeDurationMs,
        @NotBlank @Size(max = 128) String idempotencyKey
) {
}
