package com.vocab.algorithm.dto;

import com.vocab.algorithm.domain.AlgorithmResult;
import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.AlgorithmVersionStatus;
import com.vocab.algorithm.domain.MemoryState;
import com.vocab.learning.domain.UserWord;
import com.vocab.vocabulary.domain.Word;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

public record AlgorithmResultResponse(
        String id,
        String userWordId,
        String wordId,
        String wordSpelling,
        String algorithmVersionId,
        String algorithmName,
        String version,
        AlgorithmVersionStatus algorithmVersionStatus,
        boolean algorithmActive,
        String abilityType,
        BigDecimal predictedRetention,
        BigDecimal halfLife,
        BigDecimal confidence,
        Instant calculatedAt,
        String inputEventCursor,
        Map<String, Object> resultData,
        boolean current,
        Instant lastTestedAt
) {

    public static AlgorithmResultResponse from(
            AlgorithmResult result,
            AlgorithmVersion version,
            UserWord userWord,
            Word word,
            MemoryState memoryState
    ) {
        boolean current = memoryState != null
                && result.getId().equals(memoryState.getCurrentResultId());
        return new AlgorithmResultResponse(
                result.getId(),
                result.getUserWordId(),
                userWord == null ? null : userWord.getWordId(),
                word == null ? null : word.getSpelling(),
                result.getAlgorithmVersionId(),
                version == null ? null : version.getAlgorithmName(),
                version == null ? null : version.getVersion(),
                version == null ? null : version.getStatus(),
                version != null && version.getStatus() == AlgorithmVersionStatus.ACTIVE,
                result.getAbilityType(),
                result.getPredictedRetention(),
                result.getHalfLife(),
                result.getConfidence(),
                result.getCalculatedAt() == null
                        ? null
                        : result.getCalculatedAt().toInstant(ZoneOffset.UTC),
                result.getInputEventCursor(),
                result.getResultData(),
                current,
                current && memoryState.getLastTestedAt() != null
                        ? memoryState.getLastTestedAt().toInstant(ZoneOffset.UTC)
                        : null
        );
    }
}
