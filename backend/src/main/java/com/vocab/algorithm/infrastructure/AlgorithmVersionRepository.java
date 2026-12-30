package com.vocab.algorithm.infrastructure;

import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.AlgorithmVersionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlgorithmVersionRepository extends JpaRepository<AlgorithmVersion, String> {

    List<AlgorithmVersion> findByStatus(AlgorithmVersionStatus status);

    Optional<AlgorithmVersion> findFirstByStatusOrderByCreatedAtAsc(AlgorithmVersionStatus status);
}
