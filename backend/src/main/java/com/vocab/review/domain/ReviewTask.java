package com.vocab.review.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "review_task")
public class ReviewTask {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "plan_id", length = 36, nullable = false)
    private String planId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_word_id", length = 36, nullable = false)
    private String userWordId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "ability_type", length = 50, nullable = false)
    private String abilityType;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(name = "priority", precision = 10, scale = 4, nullable = false)
    private BigDecimal priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private ReviewTaskStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ReviewTask() {
    }

    public ReviewTask(
            String id,
            String planId,
            String userWordId,
            String wordId,
            String abilityType,
            LocalDateTime scheduledAt,
            BigDecimal priority,
            ReviewTaskStatus status,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.planId = planId;
        this.userWordId = userWordId;
        this.wordId = wordId;
        this.abilityType = abilityType;
        this.scheduledAt = scheduledAt;
        this.priority = priority;
        this.status = status;
        this.createdAt = createdAt;
    }

    public void complete() {
        this.status = ReviewTaskStatus.COMPLETED;
    }

    public String getId() {
        return id;
    }

    public String getPlanId() {
        return planId;
    }

    public String getUserWordId() {
        return userWordId;
    }

    public String getWordId() {
        return wordId;
    }

    public String getAbilityType() {
        return abilityType;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public BigDecimal getPriority() {
        return priority;
    }

    public ReviewTaskStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
