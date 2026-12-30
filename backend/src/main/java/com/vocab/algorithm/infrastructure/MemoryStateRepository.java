package com.vocab.algorithm.infrastructure;

import com.vocab.algorithm.domain.MemoryState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MemoryStateRepository extends JpaRepository<MemoryState, String> {

    Optional<MemoryState> findByUserWordIdAndAbilityTypeAndAlgorithmVersionId(
            String userWordId,
            String abilityType,
            String algorithmVersionId
    );

    List<MemoryState> findByUserWordIdInAndAlgorithmVersionId(
            Collection<String> userWordIds,
            String algorithmVersionId
    );

    List<MemoryState> findByUserWordIdIn(Collection<String> userWordIds);
}
