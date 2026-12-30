package com.vocab.algorithm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "algorithm_result")
public class AlgorithmResult {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_word_id", length = 36, nullable = false)
    private String userWordId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "algorithm_version_id", length = 36, nullable = false)
    private String algorithmVersionId;

    @Column(name = "ability_type", length = 50, nullable = false)
    private String abilityType;

    @Column(name = "predicted_retention", precision = 8, scale = 6)
    private BigDecimal predictedRetention;

    @Column(name = "half_life", precision = 12, scale = 4)
    private BigDecimal halfLife;

    @Column(name = "confidence", precision = 8, scale = 6)
    private BigDecimal confidence;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt;

    @Column(name = "input_event_cursor", length = 100)
    private String inputEventCursor;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "result_data")
    private Map<String, Object> resultData;

    protected AlgorithmResult() {
    }

    public AlgorithmResult(
            String id,
            String userWordId,
            String algorithmVersionId,
            String abilityType,
            BigDecimal predictedRetention,
            BigDecimal halfLife,
            BigDecimal confidence,
            LocalDateTime calculatedAt,
            String inputEventCursor,
            Map<String, Object> resultData
    ) {
        this.id = id;
        this.userWordId = userWordId;
        this.algorithmVersionId = algorithmVersionId;
        this.abilityType = abilityType;
        this.predictedRetention = predictedRetention;
        this.halfLife = halfLife;
        this.confidence = confidence;
        this.calculatedAt = calculatedAt;
        this.inputEventCursor = inputEventCursor;
        this.resultData = resultData;
    }

    public String getId() {
        return id;
    }

    public String getUserWordId() {
        return userWordId;
    }

    public String getAlgorithmVersionId() {
        return algorithmVersionId;
    }

    public String getAbilityType() {
        return abilityType;
    }

    public BigDecimal getPredictedRetention() {
        return predictedRetention;
    }

    public BigDecimal getHalfLife() {
        return halfLife;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }

    public LocalDateTime getCalculatedAt() {
        return calculatedAt;
    }

    public String getInputEventCursor() {
        return inputEventCursor;
    }

    public Map<String, Object> getResultData() {
        return resultData;
    }
}
