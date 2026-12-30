package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.LearningEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface LearningEventRepository extends
        JpaRepository<LearningEvent, String>,
        JpaSpecificationExecutor<LearningEvent> {

    Optional<LearningEvent> findByIdAndUserId(String id, String userId);

    List<LearningEvent> findByUserIdAndWordIdOrderByOccurredAtAsc(String userId, String wordId);
}
