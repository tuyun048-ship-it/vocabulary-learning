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

/**
 * 第一版自适应记忆算法。
 *
 * <p>保持率使用 R = 2^(-Δ/H)。首次有效答题根据完成度和速度估算初始半衰期，
 * 后续答题根据观察质量与预测保持率的差异调整半衰期。</p>
 */
public class AdaptiveMemoryAlgorithm implements MemoryAlgorithm {

    public static final String NAME = "adaptive";

    private final String version;
    private final BigDecimal minInitialHalfLifeHours;
    private final BigDecimal maxInitialHalfLifeHours;
    private final BigDecimal minHalfLifeHours;
    private final BigDecimal maxHalfLifeHours;
    private final BigDecimal referenceDurationMs;
    private final BigDecimal adaptivity;
    private final BigDecimal confidenceScale;
    private final BigDecimal targetRetention;
    private final BigDecimal priorityHorizonHours;

    public AdaptiveMemoryAlgorithm(String version, Map<String, Object> parameters) {
        this.version = version;
        this.minInitialHalfLifeHours =
                AlgorithmParameters.positiveDecimal(parameters, "minInitialHalfLifeHours");
        this.maxInitialHalfLifeHours =
                AlgorithmParameters.positiveDecimal(parameters, "maxInitialHalfLifeHours");
        this.minHalfLifeHours =
                AlgorithmParameters.positiveDecimal(parameters, "minHalfLifeHours");
        this.maxHalfLifeHours =
                AlgorithmParameters.positiveDecimal(parameters, "maxHalfLifeHours");
        this.referenceDurationMs =
                AlgorithmParameters.positiveDecimal(parameters, "referenceDurationMs");
        this.adaptivity = AlgorithmParameters.betweenZeroAndOne(parameters, "adaptivity");
        this.confidenceScale =
                AlgorithmParameters.positiveDecimal(parameters, "confidenceScale");
        this.targetRetention =
                AlgorithmParameters.betweenZeroAndOne(parameters, "targetRetention");
        this.priorityHorizonHours =
                AlgorithmParameters.positiveDecimal(parameters, "priorityHorizonHours");

        requireOrdered(minInitialHalfLifeHours, maxInitialHalfLifeHours, "初始半衰期");
        requireOrdered(minHalfLifeHours, maxHalfLifeHours, "半衰期");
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
        if (input.calculationTime() == null) {
            throw new IllegalArgumentException("calculationTime 不能为空");
        }
        List<AttemptEvidence> eligible = input.attempts() == null
                ? List.of()
                : input.attempts().stream()
                .filter(attempt -> attempt.isUsableFor(input.abilityType()))
                .filter(attempt -> attempt.submittedAt() != null)
                .sorted(Comparator.comparing(AttemptEvidence::submittedAt))
                .toList();

        int count = eligible.size();
        int correct = (int) eligible.stream()
                .filter(attempt -> Boolean.TRUE.equals(attempt.isCorrect()))
                .count();
        double initialHalfLife = minInitialHalfLifeHours.doubleValue();
        double halfLife = initialHalfLife;
        double hoursSinceLastAttempt = 0;
        double averageQuality = 0;
        double predictedRetention = 0;
        double confidence = 0;

        if (count > 0) {
            double firstQuality = quality(eligible.get(0));
            initialHalfLife = minInitialHalfLifeHours.doubleValue()
                    * Math.pow(
                    maxInitialHalfLifeHours.doubleValue() / minInitialHalfLifeHours.doubleValue(),
                    firstQuality
            );
            halfLife = clamp(
                    initialHalfLife,
                    minHalfLifeHours.doubleValue(),
                    maxHalfLifeHours.doubleValue()
            );
            Instant previousTime = eligible.get(0).submittedAt();
            double qualitySum = firstQuality;
            for (int i = 1; i < count; i++) {
                AttemptEvidence attempt = eligible.get(i);
                double quality = quality(attempt);
                qualitySum += quality;
                double elapsedHours = hoursBetween(previousTime, attempt.submittedAt());
                double predictedBeforeAttempt = Math.pow(2.0, -elapsedHours / halfLife);
                double adjustment = 1.0
                        + adaptivity.doubleValue() * (quality - predictedBeforeAttempt);
                halfLife = clamp(
                        halfLife * adjustment,
                        minHalfLifeHours.doubleValue(),
                        maxHalfLifeHours.doubleValue()
                );
                previousTime = attempt.submittedAt();
            }
            averageQuality = qualitySum / count;
            hoursSinceLastAttempt = hoursBetween(
                    previousTime,
                    input.calculationTime()
            );
            predictedRetention = clamp(
                    Math.pow(2.0, -hoursSinceLastAttempt / halfLife),
                    0.0,
                    1.0
            );
            confidence = clamp(
                    1.0 - Math.exp(-count / confidenceScale.doubleValue()),
                    0.0,
                    1.0
            );
        }

        double timeToTargetHours = halfLife * Math.log(1.0 / targetRetention.doubleValue())
                / Math.log(2.0);
        double reviewPriority = confidence * Math.exp(
                -timeToTargetHours / priorityHorizonHours.doubleValue()
        );
        reviewPriority = clamp(reviewPriority, 0.0, 1.0);

        BigDecimal halfLifeDecimal = decimal(halfLife, 4);
        BigDecimal retentionDecimal = decimal(predictedRetention, 6);
        BigDecimal confidenceDecimal = decimal(confidence, 6);
        BigDecimal priorityDecimal = decimal(reviewPriority, 6);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("algorithm", getAlgorithmName());
        details.put("version", getVersion());
        details.put("abilityType", input.abilityType());
        details.put("eligibleAttemptCount", count);
        details.put("correctAttemptCount", correct);
        details.put("averageQuality", decimal(averageQuality, 6));
        details.put("hoursSinceLastAttempt", decimal(hoursSinceLastAttempt, 4));
        details.put("eventCount", input.events() == null ? 0 : input.events().size());
        details.put("initialHalfLifeHours", decimal(initialHalfLife, 4));
        details.put("halfLifeHours", halfLifeDecimal);
        details.put("targetRetention", targetRetention);
        details.put("timeToTargetHours", decimal(timeToTargetHours, 4));
        details.put("reviewPriority", priorityDecimal);
        details.put("referenceDurationMs", referenceDurationMs);
        details.put("adaptivity", adaptivity);
        details.put("confidenceScale", confidenceScale);
        details.put("priorityHorizonHours", priorityHorizonHours);
        details.put("minHalfLifeHours", minHalfLifeHours);
        details.put("maxHalfLifeHours", maxHalfLifeHours);
        details.put("formula", "adaptive-half-life-quality-update");

        return new MemoryResult(
                retentionDecimal,
                halfLifeDecimal,
                confidenceDecimal,
                details
        );
    }

    private double quality(AttemptEvidence attempt) {
        double completion = attempt.completionRate() == null
                ? (Boolean.TRUE.equals(attempt.isCorrect()) ? 1.0 : 0.0)
                : attempt.completionRate().doubleValue();
        double speed = speedFactor(attempt.activeDurationMs());
        return clamp(completion * speed, 0.0, 1.0);
    }

    private double speedFactor(Long activeDurationMs) {
        if (activeDurationMs == null || activeDurationMs <= 0) {
            return 0.5;
        }
        return Math.min(
                1.0,
                referenceDurationMs.doubleValue() / activeDurationMs.doubleValue()
        );
    }

    private static double hoursBetween(Instant from, Instant to) {
        if (from == null || to == null) {
            return 0;
        }
        long millis = Duration.between(from, to).toMillis();
        return millis <= 0 ? 0 : millis / 3_600_000.0;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static BigDecimal decimal(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }

    private static void requireOrdered(BigDecimal min, BigDecimal max, String name) {
        if (max.compareTo(min) < 0) {
            throw new IllegalArgumentException(name + "上限不能小于下限");
        }
    }
}
