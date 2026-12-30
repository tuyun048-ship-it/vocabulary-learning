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
@Table(name = "session_word")
public class SessionWord {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_id", length = 36, nullable = false)
    private String sessionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private SessionWordStatus status;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected SessionWord() {
    }

    public SessionWord(
            String id,
            String sessionId,
            String wordId,
            int sequenceNo,
            SessionWordStatus status
    ) {
        this.id = id;
        this.sessionId = sessionId;
        this.wordId = wordId;
        this.sequenceNo = sequenceNo;
        this.status = status;
    }

    public void start(LocalDateTime now) {
        if (this.startedAt == null) {
            this.startedAt = now;
        }
        this.status = SessionWordStatus.IN_PROGRESS;
    }

    public void complete(LocalDateTime now) {
        if (this.startedAt == null) {
            this.startedAt = now;
        }
        this.status = SessionWordStatus.COMPLETED;
        this.completedAt = now;
    }

    public void reset() {
        this.status = SessionWordStatus.PENDING;
        this.startedAt = null;
        this.completedAt = null;
    }

    public String getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getWordId() {
        return wordId;
    }

    public Integer getSequenceNo() {
        return sequenceNo;
    }

    public SessionWordStatus getStatus() {
        return status;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
