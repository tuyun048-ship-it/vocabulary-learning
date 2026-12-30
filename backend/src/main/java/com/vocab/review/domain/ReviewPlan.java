package com.vocab.review.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "review_plan")
public class ReviewPlan {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "algorithm_version_id", length = 36, nullable = false)
    private String algorithmVersionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_type", length = 30, nullable = false)
    private ReviewPlanType planType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private ReviewPlanStatus status;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "plan_data")
    private Map<String, Object> planData;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ReviewPlan() {
    }

    public ReviewPlan(
            String id,
            String userId,
            String algorithmVersionId,
            ReviewPlanType planType,
            ReviewPlanStatus status,
            LocalDateTime generatedAt,
            Map<String, Object> planData,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.algorithmVersionId = algorithmVersionId;
        this.planType = planType;
        this.status = status;
        this.generatedAt = generatedAt;
        this.planData = planData;
        this.createdAt = createdAt;
    }

    public void supersede() {
        this.status = ReviewPlanStatus.SUPERSEDED;
    }

    public void cancel() {
        this.status = ReviewPlanStatus.CANCELLED;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getAlgorithmVersionId() {
        return algorithmVersionId;
    }

    public ReviewPlanType getPlanType() {
        return planType;
    }

    public ReviewPlanStatus getStatus() {
        return status;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public Map<String, Object> getPlanData() {
        return planData;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
