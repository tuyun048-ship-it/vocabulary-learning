package com.vocab.question.infrastructure;

import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionAttemptRepository extends
        JpaRepository<QuestionAttempt, String>,
        JpaSpecificationExecutor<QuestionAttempt> {

    Optional<QuestionAttempt> findFirstBySessionRunIdAndQuestionIdAndStatusOrderByCreatedAtDesc(
            String sessionRunId,
            String questionId,
            QuestionAttemptStatus status
    );

    List<QuestionAttempt> findBySessionRunIdOrderByCreatedAtDesc(String sessionRunId);

    List<QuestionAttempt> findBySessionRunIdAndStatus(
            String sessionRunId,
            QuestionAttemptStatus status
    );

    List<QuestionAttempt> findBySessionIdInOrderByCreatedAtAsc(Collection<String> sessionIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select attempt
            from QuestionAttempt attempt
            where attempt.sessionRunId = :sessionRunId
              and attempt.questionId = :questionId
              and attempt.status = :status
            order by attempt.createdAt desc
            """)
    List<QuestionAttempt> findForUpdate(
            @Param("sessionRunId") String sessionRunId,
            @Param("questionId") String questionId,
            @Param("status") QuestionAttemptStatus status
    );
}
