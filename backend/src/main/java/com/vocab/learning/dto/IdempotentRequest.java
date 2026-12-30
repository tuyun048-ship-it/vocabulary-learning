package com.vocab.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IdempotentRequest(
        @NotBlank @Size(max = 128) String idempotencyKey
) {
}
