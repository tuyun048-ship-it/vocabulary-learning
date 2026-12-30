package com.vocab.algorithm.domain;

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
@Table(name = "algorithm_version")
public class AlgorithmVersion {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "algorithm_name", length = 100, nullable = false)
    private String algorithmName;

    @Column(name = "version", length = 50, nullable = false)
    private String version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters")
    private Map<String, Object> parameters;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private AlgorithmVersionStatus status;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AlgorithmVersion() {
    }

    public AlgorithmVersion(
            String id,
            String algorithmName,
            String version,
            Map<String, Object> parameters,
            AlgorithmVersionStatus status,
            String description,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.algorithmName = algorithmName;
        this.version = version;
        this.parameters = parameters;
        this.status = status;
        this.description = description;
        this.createdAt = createdAt;
    }

    public void activate() {
        this.status = AlgorithmVersionStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = AlgorithmVersionStatus.INACTIVE;
    }

    public String getId() {
        return id;
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public String getVersion() {
        return version;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public AlgorithmVersionStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
