package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.RelationBuffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RelationBufferRepository extends JpaRepository<RelationBuffer, String> {

    Optional<RelationBuffer> findByUserIdAndGroupIdAndWordId(
            String userId,
            String groupId,
            String wordId
    );

    long countByUserIdAndGroupIdAndActiveTrue(String userId, String groupId);
}
