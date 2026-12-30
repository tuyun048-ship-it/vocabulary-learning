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
@Table(name = "user_word")
public class UserWord {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Enumerated(EnumType.STRING)
    @Column(name = "learning_status", length = 30, nullable = false)
    private UserWordStatus learningStatus;

    @Column(name = "first_seen_at")
    private LocalDateTime firstSeenAt;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected UserWord() {
    }

    public UserWord(
            String id,
            String userId,
            String wordId,
            UserWordStatus learningStatus,
            LocalDateTime now
    ) {
        this.id = id;
        this.userId = userId;
        this.wordId = wordId;
        this.learningStatus = learningStatus;
        this.firstSeenAt = now;
        this.lastSeenAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void startSession(UserWordStatus status, LocalDateTime now) {
        this.learningStatus = status;
        if (this.firstSeenAt == null) {
            this.firstSeenAt = now;
        }
        this.lastSeenAt = now;
        this.updatedAt = now;
    }

    public void completeSession(UserWordStatus status, LocalDateTime now) {
        this.learningStatus = status;
        this.lastSeenAt = now;
        this.updatedAt = now;
    }

    public void touch(LocalDateTime now) {
        this.lastSeenAt = now;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getWordId() {
        return wordId;
    }

    public UserWordStatus getLearningStatus() {
        return learningStatus;
    }

    public LocalDateTime getFirstSeenAt() {
        return firstSeenAt;
    }

    public LocalDateTime getLastSeenAt() {
        return lastSeenAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
