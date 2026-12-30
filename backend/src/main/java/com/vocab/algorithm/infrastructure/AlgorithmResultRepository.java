package com.vocab.algorithm.infrastructure;

import com.vocab.algorithm.domain.AlgorithmResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AlgorithmResultRepository extends
        JpaRepository<AlgorithmResult, String>,
        JpaSpecificationExecutor<AlgorithmResult> {
}
