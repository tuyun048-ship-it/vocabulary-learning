package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.SessionWord;
import com.vocab.learning.domain.SessionWordStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionWordRepository extends JpaRepository<SessionWord, String> {

    List<SessionWord> findBySessionIdOrderBySequenceNoAsc(String sessionId);

    Optional<SessionWord> findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
            String sessionId,
            SessionWordStatus status
    );

    long countBySessionId(String sessionId);

    long countBySessionIdAndStatus(String sessionId, SessionWordStatus status);

    long countBySessionIdAndStatusNot(String sessionId, SessionWordStatus status);
}
