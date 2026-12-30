package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.SessionRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRunRepository extends JpaRepository<SessionRun, String> {

    Optional<SessionRun> findFirstBySessionIdOrderByRunNumberDesc(String sessionId);
}
