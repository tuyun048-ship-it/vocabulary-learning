package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "word_sense")
public class WordSense {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "meaning_zh", length = 500, nullable = false)
    private String meaningZh;

    @Column(name = "part_of_speech", length = 50)
    private String partOfSpeech;

    @Column(name = "priority", nullable = false)
    private Integer priority;

    @Column(name = "is_primary", nullable = false)
    private Boolean isPrimary;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected WordSense() {
    }

    public String getId() {
        return id;
    }

    public String getWordId() {
        return wordId;
    }

    public String getMeaningZh() {
        return meaningZh;
    }

    public String getPartOfSpeech() {
        return partOfSpeech;
    }

    public Integer getPriority() {
        return priority;
    }

    public boolean isPrimary() {
        return Boolean.TRUE.equals(isPrimary);
    }

    public Integer getContentVersion() {
        return contentVersion;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
