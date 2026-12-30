package com.vocab.learning.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "learning_session")
public class LearningSession {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", length = 30, nullable = false)
    private SessionType sessionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private SessionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase", length = 30, nullable = false)
    private SessionPhase phase;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected LearningSession() {
    }

    public LearningSession(
            String id,
            String userId,
            SessionType sessionType,
            SessionStatus status,
            LocalDateTime startedAt,
            LocalDateTime lastActiveAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.sessionType = sessionType;
        this.status = status;
        this.phase = SessionPhase.BASE;
        this.startedAt = startedAt;
        this.lastActiveAt = lastActiveAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void touch(LocalDateTime now) {
        this.lastActiveAt = now;
        this.updatedAt = now;
    }

    public void markCompleted(LocalDateTime now) {
        this.status = SessionStatus.COMPLETED;
        this.endedAt = now;
        this.lastActiveAt = now;
        this.updatedAt = now;
    }

    public void markExited(LocalDateTime now) {
        this.status = SessionStatus.EXITED;
        this.endedAt = null;
        this.lastActiveAt = now;
        this.updatedAt = now;
    }

    public void markPaused(LocalDateTime now) {
        this.status = SessionStatus.PAUSED;
        this.endedAt = null;
        this.lastActiveAt = now;
        this.updatedAt = now;
    }

    public void reactivate(LocalDateTime now) {
        this.status = SessionStatus.ACTIVE;
        this.endedAt = null;
        this.lastActiveAt = now;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public SessionPhase getPhase() {
        return phase;
    }

    public void startRemedial() {
        this.phase = SessionPhase.REMEDIAL;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }

    public Integer getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
