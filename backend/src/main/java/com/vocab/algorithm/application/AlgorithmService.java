package com.vocab.algorithm.application;

import com.vocab.algorithm.domain.AlgorithmResult;
import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.AlgorithmVersionStatus;
import com.vocab.algorithm.domain.AttemptEvidence;
import com.vocab.algorithm.domain.LearningEventEvidence;
import com.vocab.algorithm.domain.MemoryAlgorithm;
import com.vocab.algorithm.domain.MemoryInput;
import com.vocab.algorithm.domain.MemoryResult;
import com.vocab.algorithm.domain.MemoryState;
import com.vocab.algorithm.dto.AlgorithmComparisonItem;
import com.vocab.algorithm.dto.AlgorithmComparisonResponse;
import com.vocab.algorithm.dto.AlgorithmResultQuery;
import com.vocab.algorithm.dto.AlgorithmResultResponse;
import com.vocab.algorithm.dto.AlgorithmVersionResponse;
import com.vocab.algorithm.dto.RecalculationResponse;
import com.vocab.algorithm.infrastructure.AlgorithmResultRepository;
import com.vocab.algorithm.infrastructure.AlgorithmVersionRepository;
import com.vocab.algorithm.infrastructure.MemoryStateRepository;
import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.result.PageResponse;
import com.vocab.learning.domain.LearningEvent;
import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.UserWord;
import com.vocab.learning.infrastructure.LearningEventRepository;
import com.vocab.learning.infrastructure.LearningSessionRepository;
import com.vocab.learning.infrastructure.UserWordRepository;
import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.domain.TargetAbility;
import com.vocab.question.infrastructure.QuestionAttemptRepository;
import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.infrastructure.WordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AlgorithmService {

    private static final Logger log = LoggerFactory.getLogger(AlgorithmService.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final AlgorithmVersionRepository algorithmVersionRepository;
    private final AlgorithmResultRepository algorithmResultRepository;
    private final MemoryStateRepository memoryStateRepository;
    private final MemoryAlgorithmRegistry algorithmRegistry;
    private final UserWordRepository userWordRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final QuestionAttemptRepository questionAttemptRepository;
    private final LearningEventRepository learningEventRepository;
    private final WordRepository wordRepository;

    public AlgorithmService(
            AlgorithmVersionRepository algorithmVersionRepository,
            AlgorithmResultRepository algorithmResultRepository,
            MemoryStateRepository memoryStateRepository,
            MemoryAlgorithmRegistry algorithmRegistry,
            UserWordRepository userWordRepository,
            LearningSessionRepository learningSessionRepository,
            QuestionAttemptRepository questionAttemptRepository,
            LearningEventRepository learningEventRepository,
            WordRepository wordRepository
    ) {
        this.algorithmVersionRepository = algorithmVersionRepository;
        this.algorithmResultRepository = algorithmResultRepository;
        this.memoryStateRepository = memoryStateRepository;
        this.algorithmRegistry = algorithmRegistry;
        this.userWordRepository = userWordRepository;
        this.learningSessionRepository = learningSessionRepository;
        this.questionAttemptRepository = questionAttemptRepository;
        this.learningEventRepository = learningEventRepository;
        this.wordRepository = wordRepository;
    }

    @Transactional(readOnly = true)
    public List<AlgorithmVersionResponse> getAlgorithmVersions() {
        return algorithmVersionRepository.findAll(
                        Sort.by(
                                Sort.Order.asc("createdAt"),
                                Sort.Order.asc("id")
                        )
                ).stream()
                .map(AlgorithmVersionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlgorithmVersionResponse getCurrentAlgorithm() {
        return AlgorithmVersionResponse.from(requireCurrentVersion());
    }

    @Transactional(rollbackFor = Exception.class)
    public AlgorithmVersionResponse switchAlgorithm(String versionId) {
        AlgorithmVersion target = requireVersion(versionId);
        try {
            algorithmRegistry.create(target);
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.ALGORITHM_SWITCH_FAILED,
                    "算法版本无法启用: " + exception.getMessage()
            );
        }

        List<AlgorithmVersion> activeVersions =
                algorithmVersionRepository.findByStatus(AlgorithmVersionStatus.ACTIVE);
        for (AlgorithmVersion version : activeVersions) {
            if (!version.getId().equals(target.getId())) {
                version.deactivate();
                algorithmVersionRepository.save(version);
            }
        }
        if (target.getStatus() != AlgorithmVersionStatus.ACTIVE) {
            target.activate();
            algorithmVersionRepository.save(target);
        }
        return AlgorithmVersionResponse.from(target);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public RecalculationResponse recalculate(
            String userId,
            String algorithmVersionId,
            String userWordId
    ) {
        AlgorithmVersion version = resolveVersionOrCurrent(algorithmVersionId);
        MemoryAlgorithm algorithm = createAlgorithm(version);
        LocalDateTime now = nowUtc();
        String normalizedUserWordId = normalize(userWordId);
        List<UserWord> userWords = resolveUserWords(userId, normalizedUserWordId);
        int abilityCount = TargetAbility.values().length;
        if (userWords.isEmpty()) {
            return new RecalculationResponse(
                    version.getId(),
                    version.getAlgorithmName(),
                    version.getVersion(),
                    version.getStatus() == AlgorithmVersionStatus.ACTIVE,
                    0,
                    abilityCount,
                    0,
                    now.toInstant(ZoneOffset.UTC)
            );
        }

        List<String> sessionIds = learningSessionRepository.findByUserId(userId).stream()
                .map(LearningSession::getId)
                .toList();
        List<QuestionAttempt> allAttempts = sessionIds.isEmpty()
                ? List.of()
                : questionAttemptRepository.findBySessionIdInOrderByCreatedAtAsc(sessionIds);
        Map<String, List<QuestionAttempt>> attemptsByWordId = allAttempts.stream()
                .collect(Collectors.groupingBy(QuestionAttempt::getWordId));

        int resultCount = 0;
        for (UserWord userWord : userWords) {
            List<QuestionAttempt> wordAttempts =
                    attemptsByWordId.getOrDefault(userWord.getWordId(), List.of());
            List<LearningEvent> wordEvents = learningEventRepository
                    .findByUserIdAndWordIdOrderByOccurredAtAsc(userId, userWord.getWordId());
            List<AttemptEvidence> attemptEvidence = wordAttempts.stream()
                    .map(AttemptEvidence::from)
                    .toList();
            List<LearningEventEvidence> eventEvidence = wordEvents.stream()
                    .map(LearningEventEvidence::from)
                    .toList();

            for (TargetAbility ability : TargetAbility.values()) {
                MemoryInput input = new MemoryInput(
                        userWord.getId(),
                        attemptEvidence,
                        eventEvidence,
                        ability.name(),
                        now.toInstant(ZoneOffset.UTC)
                );
                MemoryResult result;
                try {
                    result = algorithm.calculate(input);
                    validateResult(result);
                } catch (RuntimeException exception) {
                    log.error(
                            "算法计算失败 versionId={}, userWordId={}, ability={}",
                            version.getId(),
                            userWord.getId(),
                            ability,
                            exception
                    );
                    throw new BusinessException(
                            ErrorCode.ALGORITHM_CALCULATION_FAILED,
                            "算法计算失败: " + exception.getMessage()
                    );
                }

                String resultId = UUID.randomUUID().toString();
                AlgorithmResult algorithmResult = new AlgorithmResult(
                        resultId,
                        userWord.getId(),
                        version.getId(),
                        ability.name(),
                        result.predictedRetention(),
                        result.halfLife(),
                        result.confidence(),
                        now,
                        inputCursor(attemptEvidence, eventEvidence, now),
                        result.details()
                );
                algorithmResultRepository.save(algorithmResult);

                LocalDateTime lastTestedAt = lastTestedAt(wordAttempts, ability);
                upsertMemoryState(
                        userWord.getId(),
                        ability.name(),
                        version.getId(),
                        resultId,
                        lastTestedAt,
                        now
                );
                resultCount++;
            }
        }

        return new RecalculationResponse(
                version.getId(),
                version.getAlgorithmName(),
                version.getVersion(),
                version.getStatus() == AlgorithmVersionStatus.ACTIVE,
                userWords.size(),
                abilityCount,
                resultCount,
                now.toInstant(ZoneOffset.UTC)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<AlgorithmResultResponse> getAlgorithmHistory(
            String userId,
            AlgorithmResultQuery query
    ) {
        validatePage(query.page(), query.size());
        AlgorithmVersion versionFilter = query.algorithmVersionId() == null
                ? null
                : requireVersion(query.algorithmVersionId());
        List<UserWord> userWords = resolveUserWords(userId, query.userWordId());
        if (userWords.isEmpty()) {
            return new PageResponse<>(List.of(), query.page(), query.size(), 0, 0);
        }

        List<String> userWordIds = userWords.stream()
                .map(UserWord::getId)
                .toList();
        Specification<AlgorithmResult> specification =
                (root, criteriaQuery, criteriaBuilder) ->
                        root.get("userWordId").in(userWordIds);
        if (versionFilter != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("algorithmVersionId"), versionFilter.getId()));
        }
        if (query.abilityType() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("abilityType"), query.abilityType()));
        }

        Pageable pageable = PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(Sort.Order.desc("calculatedAt"), Sort.Order.desc("id"))
        );
        Page<AlgorithmResult> page = algorithmResultRepository.findAll(specification, pageable);
        List<AlgorithmResult> results = page.getContent();
        if (results.isEmpty()) {
            return PageResponse.of(List.of(), page);
        }

        Map<String, UserWord> userWordById = userWords.stream()
                .collect(Collectors.toMap(UserWord::getId, Function.identity()));
        Set<String> pageUserWordIds = results.stream()
                .map(AlgorithmResult::getUserWordId)
                .collect(Collectors.toSet());
        List<String> wordIds = pageUserWordIds.stream()
                .map(userWordById::get)
                .filter(Objects::nonNull)
                .map(UserWord::getWordId)
                .distinct()
                .toList();
        Map<String, Word> wordById = wordRepository.findAllById(wordIds).stream()
                .collect(Collectors.toMap(Word::getId, Function.identity()));
        Map<String, AlgorithmVersion> versionById = algorithmVersionRepository.findAll().stream()
                .collect(Collectors.toMap(AlgorithmVersion::getId, Function.identity()));
        Map<String, MemoryState> stateByKey = memoryStateRepository
                .findByUserWordIdIn(pageUserWordIds)
                .stream()
                .collect(Collectors.toMap(
                        state -> stateKey(
                                state.getUserWordId(),
                                state.getAbilityType(),
                                state.getAlgorithmVersionId()
                        ),
                        Function.identity()
                ));

        List<AlgorithmResultResponse> content = results.stream()
                .map(result -> {
                    UserWord userWord = userWordById.get(result.getUserWordId());
                    Word word = userWord == null ? null : wordById.get(userWord.getWordId());
                    AlgorithmVersion version = versionById.get(result.getAlgorithmVersionId());
                    MemoryState state = stateByKey.get(stateKey(
                            result.getUserWordId(),
                            result.getAbilityType(),
                            result.getAlgorithmVersionId()
                    ));
                    return AlgorithmResultResponse.from(result, version, userWord, word, state);
                })
                .toList();
        return PageResponse.of(content, page);
    }

    @Transactional(readOnly = true)
    public AlgorithmComparisonResponse compareAlgorithms(
            String userId,
            String versionAId,
            String versionBId,
            String abilityType
    ) {
        AlgorithmVersion versionA = requireVersion(versionAId);
        AlgorithmVersion versionB = requireVersion(versionBId);
        String normalizedAbility = normalize(abilityType);
        List<UserWord> userWords = userWordRepository.findByUserId(userId);
        List<AlgorithmComparisonItem> items = new ArrayList<>();

        if (!userWords.isEmpty()) {
            List<String> userWordIds = userWords.stream()
                    .map(UserWord::getId)
                    .toList();
            List<MemoryState> statesA = memoryStateRepository
                    .findByUserWordIdInAndAlgorithmVersionId(userWordIds, versionA.getId());
            List<MemoryState> statesB = memoryStateRepository
                    .findByUserWordIdInAndAlgorithmVersionId(userWordIds, versionB.getId());
            Map<StateKey, MemoryState> stateMapA = statesA.stream()
                    .collect(Collectors.toMap(
                            state -> new StateKey(state.getUserWordId(), state.getAbilityType()),
                            Function.identity(),
                            (first, second) -> first
                    ));
            Map<StateKey, MemoryState> stateMapB = statesB.stream()
                    .collect(Collectors.toMap(
                            state -> new StateKey(state.getUserWordId(), state.getAbilityType()),
                            Function.identity(),
                            (first, second) -> first
                    ));
            Set<StateKey> keys = new HashSet<>(stateMapA.keySet());
            keys.addAll(stateMapB.keySet());

            Set<String> resultIds = new HashSet<>();
            statesA.stream()
                    .map(MemoryState::getCurrentResultId)
                    .filter(Objects::nonNull)
                    .forEach(resultIds::add);
            statesB.stream()
                    .map(MemoryState::getCurrentResultId)
                    .filter(Objects::nonNull)
                    .forEach(resultIds::add);
            Map<String, AlgorithmResult> resultById = resultIds.isEmpty()
                    ? Map.of()
                    : algorithmResultRepository.findAllById(resultIds).stream()
                    .collect(Collectors.toMap(AlgorithmResult::getId, Function.identity()));

            Map<String, UserWord> userWordById = userWords.stream()
                    .collect(Collectors.toMap(UserWord::getId, Function.identity()));
            Map<String, Word> wordById = wordRepository.findAllById(
                            userWords.stream().map(UserWord::getWordId).distinct().toList()
                    ).stream()
                    .collect(Collectors.toMap(Word::getId, Function.identity()));

            for (StateKey key : keys) {
                if (normalizedAbility != null && !normalizedAbility.equals(key.abilityType())) {
                    continue;
                }
                MemoryState stateA = stateMapA.get(key);
                MemoryState stateB = stateMapB.get(key);
                AlgorithmResult resultA = stateA == null
                        ? null
                        : resultById.get(stateA.getCurrentResultId());
                AlgorithmResult resultB = stateB == null
                        ? null
                        : resultById.get(stateB.getCurrentResultId());
                if (resultA == null && resultB == null) {
                    continue;
                }

                UserWord userWord = userWordById.get(key.userWordId());
                Word word = userWord == null ? null : wordById.get(userWord.getWordId());
                AlgorithmResultResponse responseA = resultA == null
                        ? null
                        : AlgorithmResultResponse.from(
                                resultA,
                                versionA,
                                userWord,
                                word,
                                stateA
                        );
                AlgorithmResultResponse responseB = resultB == null
                        ? null
                        : AlgorithmResultResponse.from(
                                resultB,
                                versionB,
                                userWord,
                                word,
                                stateB
                        );
                items.add(new AlgorithmComparisonItem(
                        key.userWordId(),
                        userWord == null ? null : userWord.getWordId(),
                        word == null ? null : word.getSpelling(),
                        key.abilityType(),
                        responseA,
                        responseB,
                        delta(
                                resultA == null ? null : resultA.getPredictedRetention(),
                                resultB == null ? null : resultB.getPredictedRetention(),
                                6
                        ),
                        delta(
                                resultA == null ? null : resultA.getHalfLife(),
                                resultB == null ? null : resultB.getHalfLife(),
                                4
                        ),
                        delta(
                                resultA == null ? null : resultA.getConfidence(),
                                resultB == null ? null : resultB.getConfidence(),
                                6
                        )
                ));
            }

            items.sort(Comparator
                    .comparing(
                            AlgorithmComparisonItem::wordSpelling,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    )
                    .thenComparing(
                            AlgorithmComparisonItem::abilityType,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ));
        }

        return new AlgorithmComparisonResponse(
                AlgorithmVersionResponse.from(versionA),
                AlgorithmVersionResponse.from(versionB),
                items.size(),
                items
        );
    }

    private AlgorithmVersion requireCurrentVersion() {
        return algorithmVersionRepository
                .findFirstByStatusOrderByCreatedAtAsc(AlgorithmVersionStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.ALGORITHM_NOT_FOUND,
                        "当前没有启用中的算法版本"
                ));
    }

    private AlgorithmVersion requireVersion(String versionId) {
        String normalized = normalize(versionId);
        if (normalized == null) {
            throw new BusinessException(ErrorCode.ALGORITHM_NOT_FOUND);
        }
        return algorithmVersionRepository.findById(normalized)
                .orElseThrow(() -> new BusinessException(ErrorCode.ALGORITHM_NOT_FOUND));
    }

    private AlgorithmVersion resolveVersionOrCurrent(String versionId) {
        String normalized = normalize(versionId);
        return normalized == null ? requireCurrentVersion() : requireVersion(normalized);
    }

    private MemoryAlgorithm createAlgorithm(AlgorithmVersion version) {
        try {
            return algorithmRegistry.create(version);
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.ALGORITHM_VERSION_INVALID,
                    "算法版本无法创建: " + exception.getMessage()
            );
        }
    }

    private List<UserWord> resolveUserWords(String userId, String userWordId) {
        if (userWordId == null) {
            return userWordRepository.findByUserId(userId);
        }
        UserWord userWord = userWordRepository.findById(userWordId)
                .filter(candidate -> candidate.getUserId().equals(userId))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.COMMON_RESOURCE_NOT_FOUND,
                        "用户单词不存在"
                ));
        return List.of(userWord);
    }

    private void upsertMemoryState(
            String userWordId,
            String abilityType,
            String algorithmVersionId,
            String resultId,
            LocalDateTime lastTestedAt,
            LocalDateTime now
    ) {
        MemoryState state = memoryStateRepository
                .findByUserWordIdAndAbilityTypeAndAlgorithmVersionId(
                        userWordId,
                        abilityType,
                        algorithmVersionId
                )
                .orElseGet(() -> new MemoryState(
                        UUID.randomUUID().toString(),
                        userWordId,
                        abilityType,
                        algorithmVersionId,
                        resultId,
                        lastTestedAt,
                        now
                ));
        state.updateCurrentResult(resultId, lastTestedAt, now);
        memoryStateRepository.save(state);
    }

    private static LocalDateTime lastTestedAt(
            List<QuestionAttempt> attempts,
            TargetAbility ability
    ) {
        return attempts.stream()
                .filter(attempt -> attempt.getStatus() == QuestionAttemptStatus.SUBMITTED)
                .filter(attempt -> Boolean.TRUE.equals(attempt.getEvidenceEligible()))
                .filter(attempt -> attempt.getTargetAbility() == ability)
                .map(QuestionAttempt::getSubmittedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
    }

    private static String inputCursor(
            List<AttemptEvidence> attempts,
            List<LearningEventEvidence> events,
            LocalDateTime now
    ) {
        String cursor = "attempts=" + attempts.size()
                + ";events=" + events.size()
                + ";at=" + now.toInstant(ZoneOffset.UTC);
        return cursor.length() <= 100 ? cursor : cursor.substring(0, 100);
    }

    private static void validateResult(MemoryResult result) {
        if (result == null) {
            throw new IllegalArgumentException("算法返回结果为空");
        }
        if (result.predictedRetention() == null
                || result.halfLife() == null
                || result.confidence() == null) {
            throw new IllegalArgumentException("算法结果缺少必要字段");
        }
        if (result.predictedRetention().signum() < 0
                || result.predictedRetention().compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("predictedRetention 超出范围");
        }
        if (result.halfLife().signum() <= 0) {
            throw new IllegalArgumentException("halfLife 必须大于 0");
        }
        if (result.confidence().signum() < 0
                || result.confidence().compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("confidence 超出范围");
        }
    }

    private static BigDecimal delta(BigDecimal valueA, BigDecimal valueB, int scale) {
        if (valueA == null || valueB == null) {
            return null;
        }
        return valueA.subtract(valueB).setScale(scale, RoundingMode.HALF_UP);
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "分页参数不合法");
        }
    }

    private static String stateKey(
            String userWordId,
            String abilityType,
            String algorithmVersionId
    ) {
        return userWordId + "|" + abilityType + "|" + algorithmVersionId;
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }

    private record StateKey(String userWordId, String abilityType) {
    }
}
