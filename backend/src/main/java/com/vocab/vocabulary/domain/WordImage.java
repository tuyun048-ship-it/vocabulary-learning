package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "word_image")
public class WordImage {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "image_url", length = 1000, nullable = false)
    private String imageUrl;

    @Column(name = "alt_text", length = 255)
    private String altText;

    @Column(name = "priority", nullable = false)
    private Integer priority;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected WordImage() {
    }

    public String getId() {
        return id;
    }

    public String getWordId() {
        return wordId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getAltText() {
        return altText;
    }

    public Integer getPriority() {
        return priority;
    }

    public Integer getContentVersion() {
        return contentVersion;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
