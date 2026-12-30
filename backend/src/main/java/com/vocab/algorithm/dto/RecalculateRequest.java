package com.vocab.algorithm.dto;

import jakarta.validation.constraints.Size;

public record RecalculateRequest(
        @Size(max = 36) String algorithmVersionId,
        @Size(max = 36) String userWordId
) {
}
