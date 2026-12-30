package com.vocab.settings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSettingsRequest(
        @NotNull @Min(10) @Max(50) Integer learningWordLimit,
        @NotNull @Min(10) @Max(50) Integer reviewWordLimit,
        @NotNull @Min(10) @Max(50) Integer reviewTaskLimit
) {
}
