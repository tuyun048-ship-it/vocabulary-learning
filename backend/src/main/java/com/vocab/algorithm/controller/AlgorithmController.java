package com.vocab.algorithm.controller;

import com.vocab.algorithm.application.AlgorithmService;
import com.vocab.algorithm.dto.AlgorithmComparisonResponse;
import com.vocab.algorithm.dto.AlgorithmResultQuery;
import com.vocab.algorithm.dto.AlgorithmResultResponse;
import com.vocab.algorithm.dto.AlgorithmVersionResponse;
import com.vocab.algorithm.dto.RecalculateRequest;
import com.vocab.algorithm.dto.RecalculationResponse;
import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.common.result.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Validated
public class AlgorithmController {

    private final AlgorithmService algorithmService;

    public AlgorithmController(AlgorithmService algorithmService) {
        this.algorithmService = algorithmService;
    }

    @GetMapping("/algorithms")
    public ApiResponse<List<AlgorithmVersionResponse>> getAlgorithmVersions() {
        return ApiResponse.success(algorithmService.getAlgorithmVersions());
    }

    @GetMapping("/algorithms/current")
    public ApiResponse<AlgorithmVersionResponse> getCurrentAlgorithm() {
        return ApiResponse.success(algorithmService.getCurrentAlgorithm());
    }

    @PostMapping("/algorithms/{id}/activate")
    public ApiResponse<AlgorithmVersionResponse> activateAlgorithm(
            @PathVariable @Size(max = 36) String id
    ) {
        return ApiResponse.success(algorithmService.switchAlgorithm(id));
    }

    @PostMapping("/algorithms/recalculate")
    public ApiResponse<RecalculationResponse> recalculate(
            @Valid @RequestBody(required = false) RecalculateRequest request
    ) {
        return ApiResponse.success(algorithmService.recalculate(
                LocalUserContext.LOCAL_USER_ID,
                request == null ? null : request.algorithmVersionId(),
                request == null ? null : request.userWordId()
        ));
    }

    @GetMapping("/algorithms/results")
    public ApiResponse<PageResponse<AlgorithmResultResponse>> getAlgorithmResults(
            @RequestParam(required = false) @Size(max = 36) String algorithmVersionId,
            @RequestParam(required = false) @Size(max = 36) String userWordId,
            @RequestParam(required = false) @Size(max = 50) String abilityType,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        AlgorithmResultQuery query = new AlgorithmResultQuery(
                algorithmVersionId,
                userWordId,
                abilityType,
                page,
                size
        );
        return ApiResponse.success(
                algorithmService.getAlgorithmHistory(LocalUserContext.LOCAL_USER_ID, query)
        );
    }

    @GetMapping("/algorithms/compare")
    public ApiResponse<AlgorithmComparisonResponse> compareAlgorithms(
            @RequestParam @Size(max = 36) String versionA,
            @RequestParam @Size(max = 36) String versionB,
            @RequestParam(required = false) @Size(max = 50) String abilityType
    ) {
        return ApiResponse.success(algorithmService.compareAlgorithms(
                LocalUserContext.LOCAL_USER_ID,
                versionA,
                versionB,
                abilityType
        ));
    }
}
