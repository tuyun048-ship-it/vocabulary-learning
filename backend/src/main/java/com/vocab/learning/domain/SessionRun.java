package com.vocab.learning.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "session_run")
public class SessionRun {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_id", length = 36, nullable = false)
    private String sessionId;

    @Column(name = "run_number", nullable = false)
    private Integer runNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private SessionRunStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "restart_reason", length = 100)
    private String restartReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected SessionRun() {
    }

    public SessionRun(
            String id,
            String sessionId,
            int runNumber,
            SessionRunStatus status,
            LocalDateTime startedAt,
            String restartReason,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.sessionId = sessionId;
        this.runNumber = runNumber;
        this.status = status;
        this.startedAt = startedAt;
        this.restartReason = restartReason;
        this.createdAt = createdAt;
    }

    public void finish(SessionRunStatus status, LocalDateTime now) {
        this.status = status;
        if (this.endedAt == null) {
            this.endedAt = now;
        }
    }

    public String getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public Integer getRunNumber() {
        return runNumber;
    }

    public SessionRunStatus getStatus() {
        return status;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public String getRestartReason() {
        return restartReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
