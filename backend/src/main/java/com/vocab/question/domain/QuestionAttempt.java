package com.vocab.question.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "question_attempt")
public class QuestionAttempt {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_id", length = 36, nullable = false)
    private String sessionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_run_id", length = 36, nullable = false)
    private String sessionRunId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "session_word_id", length = 36)
    private String sessionWordId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "question_id", length = 36, nullable = false)
    private String questionId;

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
    @Column(name = "answer_content")
    private Map<String, Object> answerContent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "correct_answer")
    private Map<String, Object> correctAnswer;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "error_type", length = 50)
    private String errorType;

    @Column(name = "completion_rate", precision = 5, scale = 4)
    private BigDecimal completionRate;

    @Column(name = "active_duration_ms")
    private Long activeDurationMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private QuestionAttemptStatus status;

    @Column(name = "evidence_eligible", nullable = false)
    private Boolean evidenceEligible;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected QuestionAttempt() {
    }

    public QuestionAttempt(
            String id,
            String sessionId,
            String sessionRunId,
            String sessionWordId,
            String questionId,
            String wordId,
            String senseId,
            QuestionType questionType,
            TargetAbility targetAbility,
            Byte difficultyLevel,
            Map<String, Object> correctAnswer,
            LocalDateTime startedAt,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.sessionId = sessionId;
        this.sessionRunId = sessionRunId;
        this.sessionWordId = sessionWordId;
        this.questionId = questionId;
        this.wordId = wordId;
        this.senseId = senseId;
        this.questionType = questionType;
        this.targetAbility = targetAbility;
        this.difficultyLevel = difficultyLevel;
        this.correctAnswer = correctAnswer;
        this.status = QuestionAttemptStatus.IN_PROGRESS;
        this.evidenceEligible = true;
        this.startedAt = startedAt;
        this.createdAt = createdAt;
    }

    public void markSubmitted(
            Map<String, Object> answerContent,
            boolean correct,
            String errorType,
            BigDecimal completionRate,
            long activeDurationMs,
            LocalDateTime now
    ) {
        this.answerContent = answerContent;
        this.isCorrect = correct;
        this.errorType = errorType;
        this.completionRate = completionRate;
        this.activeDurationMs = activeDurationMs;
        this.status = QuestionAttemptStatus.SUBMITTED;
        this.submittedAt = now;
    }

    public void markRetry() {
        this.evidenceEligible = false;
    }

    public void markAbandoned(long activeDurationMs) {
        this.status = QuestionAttemptStatus.ABANDONED;
        this.evidenceEligible = false;
        this.activeDurationMs = activeDurationMs;
        this.submittedAt = null;
    }

    public String getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getSessionRunId() {
        return sessionRunId;
    }

    public String getSessionWordId() {
        return sessionWordId;
    }

    public String getQuestionId() {
        return questionId;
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

    public Map<String, Object> getAnswerContent() {
        return answerContent;
    }

    public Map<String, Object> getCorrectAnswer() {
        return correctAnswer;
    }

    public Boolean getIsCorrect() {
        return isCorrect;
    }

    public String getErrorType() {
        return errorType;
    }

    public BigDecimal getCompletionRate() {
        return completionRate;
    }

    public Long getActiveDurationMs() {
        return activeDurationMs;
    }

    public QuestionAttemptStatus getStatus() {
        return status;
    }

    public Boolean getEvidenceEligible() {
        return evidenceEligible;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
