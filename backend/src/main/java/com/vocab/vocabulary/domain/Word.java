package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "word")
public class Word {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "spelling", length = 100, nullable = false)
    private String spelling;

    @Column(name = "phonetic_uk", length = 100)
    private String phoneticUk;

    @Column(name = "phonetic_us", length = 100)
    private String phoneticUs;

    @Column(name = "difficulty_level")
    private Byte difficultyLevel;

    @Column(name = "frequency_level", length = 30)
    private String frequencyLevel;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Word() {
    }

    public String getId() {
        return id;
    }

    public String getSpelling() {
        return spelling;
    }

    public String getPhoneticUk() {
        return phoneticUk;
    }

    public String getPhoneticUs() {
        return phoneticUs;
    }

    public Byte getDifficultyLevel() {
        return difficultyLevel;
    }

    public String getFrequencyLevel() {
        return frequencyLevel;
    }

    public Integer getContentVersion() {
        return contentVersion;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
