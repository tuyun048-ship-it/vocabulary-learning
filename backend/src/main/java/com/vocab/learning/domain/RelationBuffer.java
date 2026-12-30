package com.vocab.learning.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "relation_buffer")
public class RelationBuffer {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "group_id", length = 36, nullable = false)
    private String groupId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected RelationBuffer() {
    }

    public RelationBuffer(
            String id,
            String userId,
            String groupId,
            String wordId,
            LocalDateTime now
    ) {
        this.id = id;
        this.userId = userId;
        this.groupId = groupId;
        this.wordId = wordId;
        this.active = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void deactivate(LocalDateTime now) {
        this.active = false;
        this.updatedAt = now;
    }

    public void reactivate(LocalDateTime now) {
        this.active = true;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getWordId() {
        return wordId;
    }

    public boolean isActive() {
        return active;
    }
}
