package com.vocab.vocabulary.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "word_form")
public class WordForm {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "word_id", length = 36, nullable = false)
    private String wordId;

    @Column(name = "form", length = 100, nullable = false)
    private String form;

    @Column(name = "form_type", length = 30)
    private String formType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected WordForm() {
    }

    public String getId() {
        return id;
    }

    public String getWordId() {
        return wordId;
    }

    public String getForm() {
        return form;
    }

    public String getFormType() {
        return formType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
