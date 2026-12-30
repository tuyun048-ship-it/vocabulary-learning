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
import java.util.Map;

@Entity
@Table(name = "learning_event")
public class LearningEvent {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_id", length = 36)
    private String sessionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_run_id", length = 36)
    private String sessionRunId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36)
    private String wordId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", length = 50, nullable = false)
    private LearningEventType eventType;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "event_data")
    private Map<String, Object> eventData;

    @Column(name = "validity", length = 30, nullable = false)
    private String validity;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected LearningEvent() {
    }

    public LearningEvent(
            String id,
            String userId,
            String sessionId,
            String sessionRunId,
            String wordId,
            LearningEventType eventType,
            LocalDateTime occurredAt,
            Map<String, Object> eventData,
            String validity,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.sessionId = sessionId;
        this.sessionRunId = sessionRunId;
        this.wordId = wordId;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.eventData = eventData;
        this.validity = validity;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getSessionRunId() {
        return sessionRunId;
    }

    public String getWordId() {
        return wordId;
    }

    public LearningEventType getEventType() {
        return eventType;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public Map<String, Object> getEventData() {
        return eventData;
    }

    public String getValidity() {
        return validity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
