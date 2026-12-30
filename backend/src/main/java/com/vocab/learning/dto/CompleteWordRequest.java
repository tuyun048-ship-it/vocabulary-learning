package com.vocab.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompleteWordRequest(
        @NotBlank @Size(max = 36) String wordId
) {
}
