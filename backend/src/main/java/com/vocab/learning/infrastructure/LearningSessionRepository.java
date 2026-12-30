package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LearningSessionRepository extends JpaRepository<LearningSession, String> {

    Optional<LearningSession> findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
            String userId,
            Collection<SessionStatus> statuses
    );

    List<LearningSession> findByUserId(String userId);
}
