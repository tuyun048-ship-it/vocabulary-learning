package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "example_sentence")
public class ExampleSentence {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "sense_id", length = 36)
    private String senseId;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "sentence_en", nullable = false)
    private String sentenceEn;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "sentence_zh")
    private String sentenceZh;

    @Column(name = "difficulty_level", nullable = false)
    private Byte difficultyLevel;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ExampleSentence() {
    }

    public String getId() {
        return id;
    }

    public String getWordId() {
        return wordId;
    }

    public String getSenseId() {
        return senseId;
    }

    public String getSentenceEn() {
        return sentenceEn;
    }

    public String getSentenceZh() {
        return sentenceZh;
    }

    public Byte getDifficultyLevel() {
        return difficultyLevel;
    }

    public Integer getContentVersion() {
        return contentVersion;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
