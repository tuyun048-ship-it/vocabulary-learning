package com.vocab.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StartQuestionRequest(
        @NotBlank @Size(max = 36) String sessionId,
        @NotBlank @Size(max = 36) String sessionRunId,
        Boolean retry
) {
}
