package com.vocab.algorithm.dto;

import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.AlgorithmVersionStatus;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

public record AlgorithmVersionResponse(
        String id,
        String algorithmName,
        String version,
        Map<String, Object> parameters,
        AlgorithmVersionStatus status,
        String description,
        Instant createdAt,
        boolean current
) {

    public static AlgorithmVersionResponse from(AlgorithmVersion version) {
        return new AlgorithmVersionResponse(
                version.getId(),
                version.getAlgorithmName(),
                version.getVersion(),
                version.getParameters() == null ? Map.of() : version.getParameters(),
                version.getStatus(),
                version.getDescription(),
                version.getCreatedAt() == null
                        ? null
                        : version.getCreatedAt().toInstant(ZoneOffset.UTC),
                version.getStatus() == AlgorithmVersionStatus.ACTIVE
        );
    }
}
