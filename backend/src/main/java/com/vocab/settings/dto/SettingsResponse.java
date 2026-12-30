package com.vocab.settings.dto;

public record SettingsResponse(
        int learningWordLimit,
        int reviewWordLimit,
        int reviewTaskLimit,
        int minWordLimit,
        int maxWordLimit
) {
}
