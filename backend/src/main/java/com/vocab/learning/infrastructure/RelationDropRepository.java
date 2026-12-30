package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.RelationDrop;
import com.vocab.learning.domain.RelationDropStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface RelationDropRepository extends JpaRepository<RelationDrop, String> {

    boolean existsByUserIdAndGroupId(String userId, String groupId);

    Optional<RelationDrop> findFirstByUserIdAndSessionIdAndTargetWordIdAndStatusOrderByCreatedAtDesc(
            String userId,
            String sessionId,
            String targetWordId,
            RelationDropStatus status
    );

    Optional<RelationDrop> findFirstByUserIdAndSessionIdAndQuestionIdAndStatusInOrderByCreatedAtDesc(
            String userId,
            String sessionId,
            String questionId,
            Collection<RelationDropStatus> statuses
    );
}
