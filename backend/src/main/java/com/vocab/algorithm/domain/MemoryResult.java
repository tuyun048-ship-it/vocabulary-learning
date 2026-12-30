package com.vocab.algorithm.domain;

import java.math.BigDecimal;
import java.util.Map;

public record MemoryResult(
        BigDecimal predictedRetention,
        BigDecimal halfLife,
        BigDecimal confidence,
        Map<String, Object> details
) {
}
