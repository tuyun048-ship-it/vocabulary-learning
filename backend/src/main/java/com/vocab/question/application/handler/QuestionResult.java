package com.vocab.question.application.handler;

import java.math.BigDecimal;
import java.util.Map;

public record QuestionResult(
        boolean correct,
        BigDecimal completionRate,
        String errorType,
        Map<String, Object> details
) {
}
