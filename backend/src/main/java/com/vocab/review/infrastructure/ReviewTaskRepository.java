package com.vocab.review.infrastructure;

import com.vocab.review.domain.ReviewTask;
import com.vocab.review.domain.ReviewTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewTaskRepository extends JpaRepository<ReviewTask, String> {

    List<ReviewTask> findByPlanIdOrderByPriorityDescScheduledAtAscIdAsc(String planId);

    long countByPlanId(String planId);

    long countByPlanIdAndStatus(String planId, ReviewTaskStatus status);

    Optional<ReviewTask> findFirstByPlanIdAndStatusOrderByScheduledAtAscIdAsc(
            String planId,
            ReviewTaskStatus status
    );
}
