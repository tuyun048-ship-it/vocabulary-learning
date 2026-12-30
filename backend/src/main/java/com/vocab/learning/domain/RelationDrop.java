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
@Table(name = "relation_drop")
public class RelationDrop {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_id", length = 36, nullable = false)
    private String sessionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "group_id", length = 36, nullable = false)
    private String groupId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "target_word_id", length = 36, nullable = false)
    private String targetWordId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "question_id", length = 36, nullable = false)
    private String questionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private RelationDropStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected RelationDrop() {
    }

    public RelationDrop(
            String id,
            String userId,
            String sessionId,
            String groupId,
            String targetWordId,
            String questionId,
            LocalDateTime now
    ) {
        this.id = id;
        this.userId = userId;
        this.sessionId = sessionId;
        this.groupId = groupId;
        this.targetWordId = targetWordId;
        this.questionId = questionId;
        this.status = RelationDropStatus.PENDING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void markCorrect(LocalDateTime now) {
        this.status = RelationDropStatus.CORRECT;
        this.updatedAt = now;
    }

    public void markWrong(LocalDateTime now) {
        this.status = RelationDropStatus.WRONG;
        this.updatedAt = now;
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

    public String getGroupId() {
        return groupId;
    }

    public String getTargetWordId() {
        return targetWordId;
    }

    public String getQuestionId() {
        return questionId;
    }

    public RelationDropStatus getStatus() {
        return status;
    }
}
