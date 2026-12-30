package com.vocab.review.application;

import com.vocab.algorithm.domain.AlgorithmResult;
import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.AlgorithmVersionStatus;
import com.vocab.algorithm.domain.MemoryState;
import com.vocab.algorithm.infrastructure.AlgorithmResultRepository;
import com.vocab.algorithm.infrastructure.AlgorithmVersionRepository;
import com.vocab.algorithm.infrastructure.MemoryStateRepository;
import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.idempotency.IdempotencyRecord;
import com.vocab.common.idempotency.IdempotencyRecordRepository;
import com.vocab.learning.domain.SessionType;
import com.vocab.learning.domain.UserWord;
import com.vocab.learning.infrastructure.UserWordRepository;
import com.vocab.review.domain.ReviewPlan;
import com.vocab.review.domain.ReviewPlanStatus;
import com.vocab.review.domain.ReviewPlanType;
import com.vocab.review.domain.ReviewTask;
import com.vocab.review.domain.ReviewTaskStatus;
import com.vocab.review.dto.ReviewPlanResponse;
import com.vocab.review.dto.ReviewTaskResponse;
import com.vocab.review.infrastructure.ReviewPlanRepository;
import com.vocab.review.infrastructure.ReviewTaskRepository;
import com.vocab.settings.application.SettingsService;
import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.infrastructure.WordRepository;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private static final BigDecimal DEFAULT_TARGET_RETENTION = new BigDecimal("0.9");
    private static final double DEFAULT_PRIORITY_HORIZON_HOURS = 24.0;
    private static final String IDEMPOTENCY_TYPE = "COMPLETE_REVIEW_TASK";
    private static final String IDEMPOTENCY_COMPLETED = "COMPLETED";
    private static final long IDEMPOTENCY_TTL_DAYS = 1;

    private final ReviewPlanRepository reviewPlanRepository;
    private final ReviewTaskRepository reviewTaskRepository;
    private final AlgorithmVersionRepository algorithmVersionRepository;
    private final MemoryStateRepository memoryStateRepository;
    private final AlgorithmResultRepository algorithmResultRepository;
    private final UserWordRepository userWordRepository;
    private final WordRepository wordRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final SettingsService settingsService;

    public ReviewService(
            ReviewPlanRepository reviewPlanRepository,
            ReviewTaskRepository reviewTaskRepository,
            AlgorithmVersionRepository algorithmVersionRepository,
            MemoryStateRepository memoryStateRepository,
            AlgorithmResultRepository algorithmResultRepository,
            UserWordRepository userWordRepository,
            WordRepository wordRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            SettingsService settingsService
    ) {
        this.reviewPlanRepository = reviewPlanRepository;
        this.reviewTaskRepository = reviewTaskRepository;
        this.algorithmVersionRepository = algorithmVersionRepository;
        this.memoryStateRepository = memoryStateRepository;
        this.algorithmResultRepository = algorithmResultRepository;
        this.userWordRepository = userWordRepository;
        this.wordRepository = wordRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.settingsService = settingsService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewPlanResponse generateFirstLearningPlan(String userId) {
        return generatePlan(userId, ReviewPlanType.FIRST_LEARNING);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewPlanResponse generateReviewPlan(String userId) {
        return generatePlan(userId, ReviewPlanType.REVIEW);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewPlanResponse generatePlanForSession(String userId, SessionType sessionType) {
        ReviewPlanType planType = sessionType == SessionType.FIRST_LEARNING
                ? ReviewPlanType.FIRST_LEARNING
                : ReviewPlanType.REVIEW;
        return generatePlan(userId, planType);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewPlanResponse rebuildReviewPlan(String userId) {
        ReviewPlanType planType = reviewPlanRepository
                .findFirstByUserIdAndStatusOrderByGeneratedAtDescCreatedAtDesc(
                        userId,
                        ReviewPlanStatus.ACTIVE
                )
                .map(ReviewPlan::getPlanType)
                .orElse(ReviewPlanType.REVIEW);
        return generatePlan(userId, planType);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewPlanResponse cancelReviewPlan(String userId, String planId) {
        ReviewPlan plan = requirePlan(userId, planId);
        if (plan.getStatus() == ReviewPlanStatus.ACTIVE) {
            plan.cancel();
            reviewPlanRepository.save(plan);
        }
        return buildPlanResponse(plan);
    }

    @Transactional(readOnly = true)
    public ReviewPlanResponse getCurrentReviewPlan(String userId) {
        ReviewPlan plan = reviewPlanRepository
                .findFirstByUserIdAndStatusOrderByGeneratedAtDescCreatedAtDesc(
                        userId,
                        ReviewPlanStatus.ACTIVE
                )
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_PLAN_NOT_FOUND));
        return buildPlanResponse(plan);
    }

    @Transactional(readOnly = true)
    public ReviewPlanResponse getReviewPlanDetail(String userId, String planId) {
        return buildPlanResponse(requirePlan(userId, planId));
    }

    @Transactional(readOnly = true)
    public List<ReviewTaskResponse> getReviewTasks(String userId, String planId) {
        requirePlan(userId, planId);
        List<ReviewTask> tasks = reviewTaskRepository
                .findByPlanIdOrderByPriorityDescScheduledAtAscIdAsc(planId);
        if (tasks.isEmpty()) {
            return List.of();
        }
        Map<String, Word> wordById = wordRepository.findAllById(
                        tasks.stream().map(ReviewTask::getWordId).distinct().toList()
                ).stream()
                .collect(Collectors.toMap(Word::getId, Function.identity()));
        return tasks.stream()
                .map(task -> ReviewTaskResponse.from(
                        task,
                        wordById.get(task.getWordId()) == null
                                ? null
                                : wordById.get(task.getWordId()).getSpelling()
                ))
                .toList();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ReviewTaskResponse completeReviewTask(
            String userId,
            String taskId,
            String idempotencyKey
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "idempotencyKey 不能为空");
        }
        Optional<IdempotencyRecord> existing = idempotencyRecordRepository
                .findByRequestTypeAndIdempotencyKey(IDEMPOTENCY_TYPE, idempotencyKey);
        if (existing.isPresent()) {
            if (!taskId.equals(existing.get().getRequestHash())) {
                throw new BusinessException(ErrorCode.COMMON_DUPLICATE_REQUEST, "幂等键已用于其他请求");
            }
            ReviewTask task = requireTask(userId, taskId);
            return taskResponse(task);
        }

        ReviewTask task = requireTask(userId, taskId);
        if (task.getStatus() == ReviewTaskStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.REVIEW_TASK_ALREADY_COMPLETED);
        }
        task.complete();
        reviewTaskRepository.save(task);
        LocalDateTime now = nowUtc();
        idempotencyRecordRepository.save(new IdempotencyRecord(
                UUID.randomUUID().toString(),
                idempotencyKey,
                IDEMPOTENCY_TYPE,
                taskId,
                IDEMPOTENCY_COMPLETED,
                now,
                now,
                now.plusDays(IDEMPOTENCY_TTL_DAYS)
        ));
        return taskResponse(task);
    }

    private ReviewPlanResponse generatePlan(String userId, ReviewPlanType planType) {
        AlgorithmVersion version = algorithmVersionRepository
                .findFirstByStatusOrderByCreatedAtAsc(AlgorithmVersionStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.REVIEW_PLAN_GENERATION_FAILED,
                        "没有启用中的算法版本"
                ));
        LocalDateTime now = nowUtc();
        List<UserWord> userWords = userWordRepository.findByUserId(userId);
        List<Candidate> candidates = buildCandidates(userWords, version, now);
        candidates.sort(Comparator
                .comparing(Candidate::priority)
                .reversed()
                .thenComparing(Candidate::scheduledAt)
                .thenComparing(Candidate::abilityType)
                .thenComparing(Candidate::userWordId));
        int taskLimit = settingsService.getReviewTaskLimit(userId);
        List<Candidate> selected = candidates.stream()
                .limit(taskLimit)
                .toList();

        List<ReviewPlan> activePlans = reviewPlanRepository
                .findByUserIdAndStatus(userId, ReviewPlanStatus.ACTIVE);
        for (ReviewPlan activePlan : activePlans) {
            activePlan.supersede();
        }
        reviewPlanRepository.saveAll(activePlans);

        String planId = UUID.randomUUID().toString();
        Map<String, Object> planData = new LinkedHashMap<>();
        planData.put("algorithmName", version.getAlgorithmName());
        planData.put("algorithmVersion", version.getVersion());
        planData.put("planType", planType.name());
        planData.put("taskLimit", taskLimit);
        planData.put("candidateCount", candidates.size());
        planData.put("selectedCount", selected.size());
        BigDecimal targetRetention = targetRetention(version);
        planData.put("targetRetention", targetRetention);
        planData.put("priorityHorizonHours", DEFAULT_PRIORITY_HORIZON_HOURS);
        planData.put("generatedAt", now.toInstant(ZoneOffset.UTC).toString());

        ReviewPlan plan = new ReviewPlan(
                planId,
                userId,
                version.getId(),
                planType,
                ReviewPlanStatus.ACTIVE,
                now,
                planData,
                now
        );
        reviewPlanRepository.save(plan);

        List<ReviewTask> tasks = selected.stream()
                .map(candidate -> new ReviewTask(
                        UUID.randomUUID().toString(),
                        planId,
                        candidate.userWordId(),
                        candidate.wordId(),
                        candidate.abilityType(),
                        candidate.scheduledAt(),
                        candidate.priority(),
                        ReviewTaskStatus.PENDING,
                        now
                ))
                .toList();
        reviewTaskRepository.saveAll(tasks);
        return buildPlanResponse(plan);
    }

    private List<Candidate> buildCandidates(
            List<UserWord> userWords,
            AlgorithmVersion version,
            LocalDateTime now
    ) {
        if (userWords.isEmpty()) {
            return List.of();
        }
        Map<String, UserWord> userWordById = userWords.stream()
                .collect(Collectors.toMap(UserWord::getId, Function.identity()));
        List<String> userWordIds = userWords.stream()
                .map(UserWord::getId)
                .toList();
        List<MemoryState> states = memoryStateRepository
                .findByUserWordIdInAndAlgorithmVersionId(userWordIds, version.getId());
        if (states.isEmpty()) {
            return List.of();
        }

        List<String> resultIds = states.stream()
                .map(MemoryState::getCurrentResultId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, AlgorithmResult> resultById = resultIds.isEmpty()
                ? Map.of()
                : algorithmResultRepository.findAllById(resultIds).stream()
                .collect(Collectors.toMap(AlgorithmResult::getId, Function.identity()));
        BigDecimal targetRetention = targetRetention(version);
        List<Candidate> candidates = new ArrayList<>();

        for (MemoryState state : states) {
            AlgorithmResult result = resultById.get(state.getCurrentResultId());
            if (result == null) {
                continue;
            }
            BigDecimal confidence = result.getConfidence();
            if (confidence == null || confidence.signum() <= 0) {
                continue;
            }
            UserWord userWord = userWordById.get(state.getUserWordId());
            if (userWord == null) {
                continue;
            }
            BigDecimal predictedRetention = result.getPredictedRetention() == null
                    ? BigDecimal.ZERO
                    : result.getPredictedRetention();
            double timeToTargetHours = timeToTargetHours(
                    predictedRetention,
                    result.getHalfLife(),
                    targetRetention
            );
            LocalDateTime baseTime = result.getCalculatedAt() == null
                    ? now
                    : result.getCalculatedAt();
            LocalDateTime scheduledAt = baseTime.plusSeconds(
                    Math.round(timeToTargetHours * 3600.0)
            );
            BigDecimal priority = storedPriority(result.getResultData());
            if (priority == null) {
                priority = confidence
                        .multiply(BigDecimal.valueOf(Math.exp(
                                -timeToTargetHours / DEFAULT_PRIORITY_HORIZON_HOURS
                        )))
                        .max(BigDecimal.ZERO)
                        .min(BigDecimal.ONE);
            }
            candidates.add(new Candidate(
                    userWord.getId(),
                    userWord.getWordId(),
                    state.getAbilityType(),
                    scheduledAt,
                    priority.setScale(4, RoundingMode.HALF_UP)
            ));
        }
        return candidates;
    }

    private ReviewPlanResponse buildPlanResponse(ReviewPlan plan) {
        AlgorithmVersion version = algorithmVersionRepository
                .findById(plan.getAlgorithmVersionId())
                .orElse(null);
        long taskCount = reviewTaskRepository.countByPlanId(plan.getId());
        long pendingCount = reviewTaskRepository.countByPlanIdAndStatus(
                plan.getId(),
                ReviewTaskStatus.PENDING
        );
        long completedCount = reviewTaskRepository.countByPlanIdAndStatus(
                plan.getId(),
                ReviewTaskStatus.COMPLETED
        );
        LocalDateTime nextScheduledAt = reviewTaskRepository
                .findFirstByPlanIdAndStatusOrderByScheduledAtAscIdAsc(
                        plan.getId(),
                        ReviewTaskStatus.PENDING
                )
                .map(ReviewTask::getScheduledAt)
                .orElse(null);
        return ReviewPlanResponse.from(
                plan,
                version,
                taskCount,
                pendingCount,
                completedCount,
                nextScheduledAt
        );
    }

    private ReviewPlan requirePlan(String userId, String planId) {
        return reviewPlanRepository.findByIdAndUserId(planId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_PLAN_NOT_FOUND));
    }

    private ReviewTask requireTask(String userId, String taskId) {
        ReviewTask task = reviewTaskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_TASK_NOT_FOUND));
        ReviewPlan plan = reviewPlanRepository.findById(task.getPlanId())
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_TASK_NOT_FOUND));
        if (!plan.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.REVIEW_TASK_NOT_FOUND);
        }
        return task;
    }

    private ReviewTaskResponse taskResponse(ReviewTask task) {
        String spelling = wordRepository.findById(task.getWordId())
                .map(Word::getSpelling)
                .orElse(null);
        return ReviewTaskResponse.from(task, spelling);
    }

    private static BigDecimal targetRetention(AlgorithmVersion version) {
        Map<String, Object> parameters = version.getParameters();
        if (parameters == null) {
            return DEFAULT_TARGET_RETENTION;
        }
        Object value = parameters.get("targetRetention");
        if (value == null) {
            return DEFAULT_TARGET_RETENTION;
        }
        try {
            BigDecimal target = new BigDecimal(value.toString());
            if (target.signum() > 0 && target.compareTo(BigDecimal.ONE) < 0) {
                return target;
            }
        } catch (NumberFormatException ignored) {
            // 参数不合法时使用默认目标保持率
        }
        return DEFAULT_TARGET_RETENTION;
    }

    private static double timeToTargetHours(
            BigDecimal predictedRetention,
            BigDecimal halfLife,
            BigDecimal targetRetention
    ) {
        if (predictedRetention.compareTo(targetRetention) <= 0) {
            return 0;
        }
        if (halfLife == null || halfLife.signum() <= 0) {
            return 0;
        }
        double ratio = predictedRetention.doubleValue() / targetRetention.doubleValue();
        return halfLife.doubleValue() * Math.log(ratio) / Math.log(2.0);
    }

    private static BigDecimal storedPriority(Map<String, Object> resultData) {
        if (resultData == null) {
            return null;
        }
        Object value = resultData.get("reviewPriority");
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value.toString())
                    .max(BigDecimal.ZERO)
                    .min(BigDecimal.ONE);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }

    private record Candidate(
            String userWordId,
            String wordId,
            String abilityType,
            LocalDateTime scheduledAt,
            BigDecimal priority
    ) {
    }
}
