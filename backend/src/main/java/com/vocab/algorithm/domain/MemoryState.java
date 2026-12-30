package com.vocab.algorithm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "memory_state")
public class MemoryState {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_word_id", length = 36, nullable = false)
    private String userWordId;

    @Column(name = "ability_type", length = 50, nullable = false)
    private String abilityType;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "algorithm_version_id", length = 36, nullable = false)
    private String algorithmVersionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "current_result_id", length = 36)
    private String currentResultId;

    @Column(name = "last_tested_at")
    private LocalDateTime lastTestedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MemoryState() {
    }

    public MemoryState(
            String id,
            String userWordId,
            String abilityType,
            String algorithmVersionId,
            String currentResultId,
            LocalDateTime lastTestedAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.userWordId = userWordId;
        this.abilityType = abilityType;
        this.algorithmVersionId = algorithmVersionId;
        this.currentResultId = currentResultId;
        this.lastTestedAt = lastTestedAt;
        this.updatedAt = updatedAt;
    }

    public void updateCurrentResult(
            String currentResultId,
            LocalDateTime lastTestedAt,
            LocalDateTime now
    ) {
        this.currentResultId = currentResultId;
        this.lastTestedAt = lastTestedAt;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getUserWordId() {
        return userWordId;
    }

    public String getAbilityType() {
        return abilityType;
    }

    public String getAlgorithmVersionId() {
        return algorithmVersionId;
    }

    public String getCurrentResultId() {
        return currentResultId;
    }

    public LocalDateTime getLastTestedAt() {
        return lastTestedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
