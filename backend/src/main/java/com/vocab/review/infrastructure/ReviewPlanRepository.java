package com.vocab.review.infrastructure;

import com.vocab.review.domain.ReviewPlan;
import com.vocab.review.domain.ReviewPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewPlanRepository extends JpaRepository<ReviewPlan, String> {

    Optional<ReviewPlan> findFirstByUserIdAndStatusOrderByGeneratedAtDescCreatedAtDesc(
            String userId,
            ReviewPlanStatus status
    );

    List<ReviewPlan> findByUserIdAndStatus(String userId, ReviewPlanStatus status);

    Optional<ReviewPlan> findByIdAndUserId(String id, String userId);
}
