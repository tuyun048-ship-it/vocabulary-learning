package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "pronunciation")
public class Pronunciation {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "accent", length = 10, nullable = false)
    private String accent;

    @Column(name = "audio_url", length = 1000, nullable = false)
    private String audioUrl;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Pronunciation() {
    }

    public String getId() {
        return id;
    }

    public String getWordId() {
        return wordId;
    }

    public String getAccent() {
        return accent;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
