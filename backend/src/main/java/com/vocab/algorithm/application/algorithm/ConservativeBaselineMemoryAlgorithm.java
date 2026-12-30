package com.vocab.algorithm.application.algorithm;

import com.vocab.algorithm.domain.AttemptEvidence;
import com.vocab.algorithm.domain.MemoryAlgorithm;
import com.vocab.algorithm.domain.MemoryInput;
import com.vocab.algorithm.domain.MemoryResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 阶段八接口验证用保守基线算法。真正的第一版记忆算法在阶段九实现。
 */
public class ConservativeBaselineMemoryAlgorithm implements MemoryAlgorithm {

    public static final String NAME = "conservative";

    private final String version;
    private final BigDecimal baseHalfLifeHours;
    private final BigDecimal retentionFloor;
    private final BigDecimal confidenceBase;
    private final BigDecimal confidencePerAttempt;
    private final BigDecimal maxConfidence;
    private final int recentAttemptWindow;

    public ConservativeBaselineMemoryAlgorithm(String version, Map<String, Object> parameters) {
        this.version = version;
        this.baseHalfLifeHours = AlgorithmParameters.positiveDecimal(parameters, "baseHalfLifeHours");
        this.retentionFloor = AlgorithmParameters.betweenZeroAndOne(parameters, "retentionFloor");
        this.confidenceBase = AlgorithmParameters.betweenZeroAndOne(parameters, "confidenceBase");
        this.confidencePerAttempt = AlgorithmParameters.betweenZeroAndOne(parameters, "confidencePerAttempt");
        this.maxConfidence = AlgorithmParameters.betweenZeroAndOne(parameters, "maxConfidence");
        this.recentAttemptWindow = AlgorithmParameters.positiveInt(parameters, "recentAttemptWindow");
    }

    @Override
    public String getAlgorithmName() {
        return NAME;
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public MemoryResult calculate(MemoryInput input) {
        List<AttemptEvidence> eligible = input.attempts() == null
                ? List.of()
                : input.attempts().stream()
                .filter(attempt -> attempt.isUsableFor(input.abilityType()))
                .sorted(Comparator.comparing(
                        AttemptEvidence::submittedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                ))
                .toList();
        int eligibleCount = eligible.size();
        List<AttemptEvidence> window = eligibleCount <= recentAttemptWindow
                ? eligible
                : eligible.subList(eligibleCount - recentAttemptWindow, eligibleCount);

        int total = window.size();
        int correct = (int) window.stream()
                .filter(attempt -> Boolean.TRUE.equals(attempt.isCorrect()))
                .count();
        BigDecimal accuracy = total == 0
                ? BigDecimal.ZERO.setScale(6)
                : BigDecimal.valueOf(correct)
                .divide(BigDecimal.valueOf(total), 6, RoundingMode.HALF_UP);

        BigDecimal hoursSinceLastAttempt = hoursSinceLastAttempt(window, input.calculationTime());
        BigDecimal halfLife = baseHalfLifeHours;
        BigDecimal predictedRetention = BigDecimal.ZERO;
        BigDecimal confidence = BigDecimal.ZERO;
        if (total > 0) {
            halfLife = baseHalfLifeHours.multiply(new BigDecimal("0.5").add(accuracy));
            double decay = Math.pow(2.0, -hoursSinceLastAttempt.doubleValue() / halfLife.doubleValue());
            predictedRetention = accuracy
                    .multiply(BigDecimal.valueOf(decay))
                    .max(retentionFloor)
                    .min(BigDecimal.ONE);
            confidence = confidenceBase
                    .add(confidencePerAttempt.multiply(BigDecimal.valueOf(total)))
                    .max(BigDecimal.ZERO)
                    .min(maxConfidence);
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("algorithm", getAlgorithmName());
        details.put("version", getVersion());
        details.put("abilityType", input.abilityType());
        details.put("eligibleAttemptCount", eligibleCount);
        details.put("windowAttemptCount", total);
        details.put("correctAttemptCount", correct);
        details.put("accuracy", accuracy);
        details.put("hoursSinceLastAttempt", hoursSinceLastAttempt.setScale(4, RoundingMode.HALF_UP));
        details.put("eventCount", input.events() == null ? 0 : input.events().size());
        details.put("recentAttemptWindow", recentAttemptWindow);
        details.put("maxConfidence", maxConfidence);
        details.put("retentionFloor", retentionFloor);
        details.put("formula", "conservative-recent-window-decay");

        return new MemoryResult(
                predictedRetention.setScale(6, RoundingMode.HALF_UP),
                halfLife.setScale(4, RoundingMode.HALF_UP),
                confidence.setScale(6, RoundingMode.HALF_UP),
                details
        );
    }

    private static BigDecimal hoursSinceLastAttempt(
            List<AttemptEvidence> attempts,
            Instant calculationTime
    ) {
        if (attempts.isEmpty() || calculationTime == null) {
            return BigDecimal.ZERO;
        }
        Instant latest = attempts.stream()
                .map(AttemptEvidence::submittedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        if (latest == null) {
            return BigDecimal.ZERO;
        }
        long millis = Duration.between(latest, calculationTime).toMillis();
        if (millis <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(millis)
                .divide(BigDecimal.valueOf(3_600_000), 6, RoundingMode.HALF_UP);
    }
}
