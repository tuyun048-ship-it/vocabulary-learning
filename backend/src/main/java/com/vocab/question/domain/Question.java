package com.vocab.question.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "question")
public class Question {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", length = 50, nullable = false)
    private QuestionType questionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_ability", length = 50, nullable = false)
    private TargetAbility targetAbility;

    @Column(name = "difficulty_level", nullable = false)
    private Byte difficultyLevel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "question_content", nullable = false)
    private Map<String, Object> questionContent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "correct_answer", nullable = false)
    private Map<String, Object> correctAnswer;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Question() {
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

    public QuestionType getQuestionType() {
        return questionType;
    }

    public TargetAbility getTargetAbility() {
        return targetAbility;
    }

    public Byte getDifficultyLevel() {
        return difficultyLevel;
    }

    public Map<String, Object> getQuestionContent() {
        return questionContent;
    }

    public Map<String, Object> getCorrectAnswer() {
        return correctAnswer;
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
}
