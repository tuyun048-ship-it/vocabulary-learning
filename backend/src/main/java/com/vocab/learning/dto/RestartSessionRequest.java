package com.vocab.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestartSessionRequest(
        @NotBlank @Size(max = 128) String idempotencyKey,
        @Size(max = 100) String reason
) {
}
