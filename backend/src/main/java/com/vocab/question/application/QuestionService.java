package com.vocab.question.application;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.idempotency.IdempotencyRecord;
import com.vocab.common.idempotency.IdempotencyRecordRepository;
import com.vocab.common.result.PageResponse;
import com.vocab.learning.application.LearningEventService;
import com.vocab.learning.application.LearningSessionRecoveryService;
import com.vocab.learning.application.SessionRestartRequiredException;
import com.vocab.learning.domain.LearningEventType;
import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.SessionRun;
import com.vocab.learning.domain.SessionRunStatus;
import com.vocab.learning.domain.SessionPhase;
import com.vocab.learning.application.RelationDropService;
import com.vocab.learning.domain.SessionStatus;
import com.vocab.learning.domain.SessionType;
import com.vocab.learning.domain.SessionWord;
import com.vocab.learning.domain.SessionWordStatus;
import com.vocab.learning.domain.UserWord;
import com.vocab.learning.domain.UserWordStatus;
import com.vocab.learning.dto.LearningEventCommand;
import com.vocab.learning.infrastructure.LearningSessionRepository;
import com.vocab.learning.infrastructure.SessionRunRepository;
import com.vocab.learning.infrastructure.SessionWordRepository;
import com.vocab.learning.infrastructure.UserWordRepository;
import com.vocab.question.application.handler.AnswerCommand;
import com.vocab.question.application.handler.QuestionHandler;
import com.vocab.question.application.handler.QuestionResult;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.domain.QuestionType;
import com.vocab.question.dto.QuestionAttemptResultResponse;
import com.vocab.question.dto.QuestionHistoryQuery;
import com.vocab.question.dto.QuestionResponse;
import com.vocab.question.dto.QuestionStartResponse;
import com.vocab.question.dto.StartQuestionRequest;
import com.vocab.question.dto.SubmitAnswerRequest;
import com.vocab.question.infrastructure.QuestionAttemptRepository;
import com.vocab.question.infrastructure.QuestionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String ACTIVE_QUESTION_STATUS = "ACTIVE";
    private static final String IDEMPOTENCY_TYPE = "SUBMIT_ANSWER";
    private static final String IDEMPOTENCY_COMPLETED = "COMPLETED";
    private static final long IDEMPOTENCY_TTL_DAYS = 1;
    private static final List<SessionStatus> CURRENT_SESSION_STATUSES =
            List.of(SessionStatus.ACTIVE, SessionStatus.PAUSED, SessionStatus.EXITED);

    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository questionAttemptRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final SessionRunRepository sessionRunRepository;
    private final SessionWordRepository sessionWordRepository;
    private final UserWordRepository userWordRepository;
    private final LearningEventService learningEventService;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final LearningSessionRecoveryService recoveryService;
    private final RelationDropService relationDropService;
    private final Map<QuestionType, QuestionHandler> handlers;

    public QuestionService(
            QuestionRepository questionRepository,
            QuestionAttemptRepository questionAttemptRepository,
            LearningSessionRepository learningSessionRepository,
            SessionRunRepository sessionRunRepository,
            SessionWordRepository sessionWordRepository,
            UserWordRepository userWordRepository,
            LearningEventService learningEventService,
            IdempotencyRecordRepository idempotencyRecordRepository,
            LearningSessionRecoveryService recoveryService,
            RelationDropService relationDropService,
            List<QuestionHandler> handlerList
    ) {
        this.questionRepository = questionRepository;
        this.questionAttemptRepository = questionAttemptRepository;
        this.learningSessionRepository = learningSessionRepository;
        this.sessionRunRepository = sessionRunRepository;
        this.sessionWordRepository = sessionWordRepository;
        this.userWordRepository = userWordRepository;
        this.learningEventService = learningEventService;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.recoveryService = recoveryService;
        this.relationDropService = relationDropService;
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(QuestionHandler::getType, Function.identity()));
    }

    private int retryLimit(LearningSession session) {
        if (session.getPhase() == SessionPhase.REMEDIAL) {
            return Integer.MAX_VALUE;
        }
        return session.getSessionType() == SessionType.FIRST_LEARNING ? 2 : 1;
    }

    private boolean retryAvailable(LearningSession session, QuestionAttempt attempt) {
        if (session == null
                || attempt.getStatus() != QuestionAttemptStatus.SUBMITTED
                || attempt.getIsCorrect() == null
                || Boolean.TRUE.equals(attempt.getIsCorrect())) {
            return false;
        }
        return retryCount(attempt.getSessionRunId(), attempt.getQuestionId()) < retryLimit(session);
    }

    private int retryCount(String sessionRunId, String questionId) {
        long count = questionAttemptRepository
                .findBySessionRunIdOrderByCreatedAtDesc(sessionRunId)
                .stream()
                .filter(attempt -> attempt.getQuestionId().equals(questionId))
                .filter(attempt -> attempt.getStatus() == QuestionAttemptStatus.SUBMITTED)
                .filter(attempt -> Boolean.FALSE.equals(attempt.getEvidenceEligible()))
                .count();
        return (int) count;
    }

    private static boolean isBaseQuestion(Question question) {
        return question.getQuestionType() == QuestionType.FILL_BLANK
                || question.getQuestionType() == QuestionType.MULTIPLE_CHOICE;
    }

    private static int baseQuestionOrder(Question question) {
        return question.getQuestionType() == QuestionType.FILL_BLANK ? 0 : 1;
    }

    @Transactional
    public QuestionResponse getNextQuestion(String userId, String sessionId) {
        LocalDateTime now = nowUtc();
        LearningSession session = resolveSessionForActivity(userId, sessionId, now);
        session.touch(now);
        learningSessionRepository.save(session);
        SessionRun run = requireActiveRun(session.getId());
        SessionWord currentWord = requireCurrentSessionWord(session.getId());
        if (session.getPhase() == SessionPhase.REMEDIAL) {
            return getNextRemedialQuestion(run, currentWord);
        }

        Optional<Question> pendingDrop = relationDropService.findPendingQuestion(
                userId,
                session.getId(),
                currentWord.getWordId()
        );
        if (pendingDrop.isPresent()) {
            return QuestionResponse.from(pendingDrop.get());
        }

        List<Question> questions = questionRepository
                .findByWordIdAndStatusOrderByDifficultyLevelAscIdAsc(
                        currentWord.getWordId(),
                        ACTIVE_QUESTION_STATUS
                )
                .stream()
                .filter(question -> handlers.containsKey(question.getQuestionType()))
                .filter(question -> isBaseQuestion(question))
                .sorted(Comparator.comparingInt(QuestionService::baseQuestionOrder))
                .toList();
        if (questions.isEmpty()) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "当前单词没有可用题目");
        }

        Map<String, QuestionAttempt> latestAttempts = new HashMap<>();
        for (QuestionAttempt attempt : questionAttemptRepository
                .findBySessionRunIdOrderByCreatedAtDesc(run.getId())) {
            latestAttempts.putIfAbsent(attempt.getQuestionId(), attempt);
        }

        for (Question question : questions) {
            QuestionAttempt attempt = latestAttempts.get(question.getId());
            if (attempt != null && attempt.getStatus() == QuestionAttemptStatus.IN_PROGRESS) {
                return QuestionResponse.from(question);
            }
        }
        for (Question question : questions) {
            QuestionAttempt attempt = latestAttempts.get(question.getId());
            if (attempt == null
                    || attempt.getStatus() == QuestionAttemptStatus.ABANDONED
                    || attempt.getStatus() == QuestionAttemptStatus.VOID) {
                return QuestionResponse.from(question);
            }
        }
        Optional<Question> randomDrop = relationDropService.triggerDrop(
                userId,
                session.getId(),
                currentWord.getWordId(),
                now
        );
        if (randomDrop.isPresent()) {
            return QuestionResponse.from(randomDrop.get());
        }
        throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "当前单词的题目已全部提交");
    }

    private QuestionResponse getNextRemedialQuestion(SessionRun run, SessionWord currentWord) {
        List<Question> questions = questionRepository
                .findByWordIdAndStatusOrderByDifficultyLevelAscIdAsc(
                        currentWord.getWordId(),
                        ACTIVE_QUESTION_STATUS
                )
                .stream()
                .filter(question -> handlers.containsKey(question.getQuestionType()))
                .toList();
        Map<String, QuestionAttempt> latestAttempts = new HashMap<>();
        for (QuestionAttempt attempt : questionAttemptRepository
                .findBySessionRunIdOrderByCreatedAtDesc(run.getId())) {
            latestAttempts.putIfAbsent(attempt.getQuestionId(), attempt);
        }
        for (Question question : questions) {
            QuestionAttempt attempt = latestAttempts.get(question.getId());
            if (attempt != null && attempt.getStatus() == QuestionAttemptStatus.IN_PROGRESS) {
                return QuestionResponse.from(question);
            }
        }
        for (Question question : questions) {
            QuestionAttempt attempt = latestAttempts.get(question.getId());
            if (attempt != null
                    && attempt.getStatus() == QuestionAttemptStatus.SUBMITTED
                    && Boolean.FALSE.equals(attempt.getIsCorrect())) {
                return QuestionResponse.from(question);
            }
        }
        throw new BusinessException(
                ErrorCode.QUESTION_NOT_AVAILABLE,
                "当前单词没有需要回炉的错题"
        );
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestionDetail(String questionId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
        if (!ACTIVE_QUESTION_STATUS.equals(question.getStatus())) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE);
        }
        return QuestionResponse.from(question);
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = SessionRestartRequiredException.class)
    public QuestionStartResponse startQuestion(
            String userId,
            String questionId,
            StartQuestionRequest request
    ) {
        LearningSession session = loadUserSession(userId, request.sessionId());
        LocalDateTime now = nowUtc();
        LearningSessionRecoveryService.RecoveryResult recovery =
                recoveryService.checkTimeout(session, now);
        if (recovery.restarted()) {
            throw new SessionRestartRequiredException(
                    "学习单元因超过 5 分钟未活动已重新开始，请重新获取当前单元"
            );
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.LEARN_SESSION_INVALID_STATE,
                    "当前学习单元状态不允许答题"
            );
        }
        SessionRun run = requireActiveRun(session.getId());
        if (!run.getId().equals(request.sessionRunId())) {
            throw new SessionRestartRequiredException("学习单元运行实例已变化，请重新获取当前单元");
        }
        SessionWord currentWord = requireCurrentSessionWord(session.getId());
        Question question = requireActiveQuestion(questionId);
        if (!question.getWordId().equals(currentWord.getWordId())) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "题目不属于当前单词");
        }
        QuestionHandler handler = requireHandler(question.getQuestionType());
        handler.validate(question);

        Optional<QuestionAttempt> inProgress = questionAttemptRepository
                .findFirstBySessionRunIdAndQuestionIdAndStatusOrderByCreatedAtDesc(
                        run.getId(),
                        questionId,
                        QuestionAttemptStatus.IN_PROGRESS
                );
        if (inProgress.isPresent()) {
            startCurrentWordIfNeeded(currentWord, now);
            touchSession(session, now);
            return QuestionStartResponse.from(inProgress.get(), question);
        }

        Optional<QuestionAttempt> submitted = questionAttemptRepository
                .findFirstBySessionRunIdAndQuestionIdAndStatusOrderByCreatedAtDesc(
                        run.getId(),
                        questionId,
                        QuestionAttemptStatus.SUBMITTED
                );
        if (submitted.isPresent()) {
            QuestionAttempt previousAttempt = submitted.get();
            int retriesUsed = retryCount(run.getId(), questionId);
            boolean remedial = session.getPhase() == SessionPhase.REMEDIAL;
            if ((!remedial && !Boolean.TRUE.equals(request.retry()))
                    || !Boolean.FALSE.equals(previousAttempt.getIsCorrect())
                    || (!remedial && retriesUsed >= retryLimit(session))) {
                throw new BusinessException(ErrorCode.QUESTION_ALREADY_SUBMITTED);
            }
            startCurrentWordIfNeeded(currentWord, now);
            touchSession(session, now);
            QuestionAttempt retryAttempt = new QuestionAttempt(
                    UUID.randomUUID().toString(),
                    session.getId(),
                    run.getId(),
                    currentWord.getId(),
                    question.getId(),
                    question.getWordId(),
                    question.getSenseId(),
                    question.getQuestionType(),
                    question.getTargetAbility(),
                    question.getDifficultyLevel(),
                    new HashMap<>(question.getCorrectAnswer()),
                    now,
                    now
            );
            retryAttempt.markRetry();
            questionAttemptRepository.save(retryAttempt);
            return QuestionStartResponse.from(retryAttempt, question);
        }

        startCurrentWordIfNeeded(currentWord, now);
        touchSession(session, now);
        QuestionAttempt attempt = new QuestionAttempt(
                UUID.randomUUID().toString(),
                session.getId(),
                run.getId(),
                currentWord.getId(),
                question.getId(),
                question.getWordId(),
                question.getSenseId(),
                question.getQuestionType(),
                question.getTargetAbility(),
                question.getDifficultyLevel(),
                new HashMap<>(question.getCorrectAnswer()),
                now,
                now
        );
        questionAttemptRepository.save(attempt);
        return QuestionStartResponse.from(attempt, question);
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = SessionRestartRequiredException.class)
    public QuestionAttemptResultResponse submitAnswer(
            String userId,
            String questionId,
            SubmitAnswerRequest request
    ) {
        String requestHash = hashSubmitRequest(
                request.sessionId(),
                request.sessionRunId(),
                questionId
        );
        Optional<IdempotencyRecord> existingRecord = idempotencyRecordRepository
                .findByRequestTypeAndIdempotencyKey(IDEMPOTENCY_TYPE, request.idempotencyKey());
        if (existingRecord.isPresent()) {
            if (!requestHash.equals(existingRecord.get().getRequestHash())) {
                throw new BusinessException(
                        ErrorCode.COMMON_DUPLICATE_REQUEST,
                        "幂等键已用于其他答题请求"
                );
            }
            QuestionAttempt submitted = questionAttemptRepository
                    .findFirstBySessionRunIdAndQuestionIdAndStatusOrderByCreatedAtDesc(
                            request.sessionRunId(),
                            questionId,
                            QuestionAttemptStatus.SUBMITTED
                    )
                    .orElseThrow(() -> new BusinessException(
                            ErrorCode.QUESTION_ATTEMPT_NOT_FOUND,
                            "找不到已提交的答题记录"
                    ));
            return QuestionAttemptResultResponse.from(
                    submitted,
                    retryAvailable(
                            learningSessionRepository.findById(submitted.getSessionId()).orElse(null),
                            submitted
                    )
            );
        }

        LearningSession session = loadUserSession(userId, request.sessionId());
        LocalDateTime checkNow = nowUtc();
        LearningSessionRecoveryService.RecoveryResult recovery =
                recoveryService.checkTimeout(session, checkNow);
        if (recovery.restarted()) {
            throw new SessionRestartRequiredException(
                    "学习单元因超过 5 分钟未活动已重新开始，请重新获取当前单元"
            );
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.LEARN_SESSION_INVALID_STATE,
                    "当前学习单元状态不允许答题"
            );
        }
        SessionRun run = requireActiveRun(session.getId());
        if (!run.getId().equals(request.sessionRunId())) {
            throw new SessionRestartRequiredException("学习单元运行实例已变化，请重新获取当前单元");
        }
        SessionWord currentWord = requireCurrentSessionWord(session.getId());
        Question question = requireActiveQuestion(questionId);
        if (!question.getWordId().equals(currentWord.getWordId())) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "题目不属于当前单词");
        }
        QuestionHandler handler = requireHandler(question.getQuestionType());
        handler.validate(question);

        List<QuestionAttempt> lockedAttempts = questionAttemptRepository.findForUpdate(
                run.getId(),
                questionId,
                QuestionAttemptStatus.IN_PROGRESS
        );
        if (lockedAttempts.isEmpty()) {
            Optional<QuestionAttempt> submitted = questionAttemptRepository
                    .findFirstBySessionRunIdAndQuestionIdAndStatusOrderByCreatedAtDesc(
                            run.getId(),
                            questionId,
                            QuestionAttemptStatus.SUBMITTED
                    );
            if (submitted.isPresent()) {
                throw new BusinessException(ErrorCode.QUESTION_ALREADY_SUBMITTED);
            }
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "题目尚未开始");
        }

        QuestionAttempt attempt = lockedAttempts.get(0);
        QuestionResult result = handler.evaluate(question, new AnswerCommand(request.answer()));
        LocalDateTime now = nowUtc();
        long serverDurationMs = attempt.getStartedAt() == null
                ? 0
                : Math.max(0, Duration.between(attempt.getStartedAt(), now).toMillis());
        attempt.markSubmitted(
                request.answer(),
                result.correct(),
                result.errorType(),
                result.completionRate(),
                serverDurationMs,
                now
        );
        questionAttemptRepository.save(attempt);
        relationDropService.recordResult(
                session.getUserId(),
                session.getId(),
                questionId,
                result.correct(),
                now
        );

        UserWord userWord = userWordRepository
                .findByUserIdAndWordId(session.getUserId(), question.getWordId())
                .orElseGet(() -> new UserWord(
                        UUID.randomUUID().toString(),
                        session.getUserId(),
                        question.getWordId(),
                        UserWordStatus.LEARNING,
                        now
                ));
        userWord.touch(now);
        userWordRepository.save(userWord);

        touchSession(session, now);

        Map<String, Object> eventData = new HashMap<>();
        eventData.put("attemptId", attempt.getId());
        eventData.put("questionId", question.getId());
        eventData.put("questionType", question.getQuestionType().name());
        eventData.put("targetAbility", question.getTargetAbility().name());
        eventData.put("isCorrect", result.correct());
        if (result.errorType() != null) {
            eventData.put("errorType", result.errorType());
        }
        eventData.put("completionRate", result.completionRate());
        eventData.put("activeDurationMs", serverDurationMs);
        if (request.activeDurationMs() != null) {
            eventData.put("clientActiveDurationMs", request.activeDurationMs());
        }
        if (attempt.getSessionWordId() != null) {
            eventData.put("sessionWordId", attempt.getSessionWordId());
        }
        if (result.details() != null && !result.details().isEmpty()) {
            eventData.put("evaluation", result.details());
        }
        learningEventService.recordAnswerSubmitted(new LearningEventCommand(
                session.getUserId(),
                LearningEventType.ANSWER_SUBMITTED,
                session.getId(),
                run.getId(),
                question.getWordId(),
                eventData
        ));

        idempotencyRecordRepository.save(new IdempotencyRecord(
                UUID.randomUUID().toString(),
                request.idempotencyKey(),
                IDEMPOTENCY_TYPE,
                requestHash,
                IDEMPOTENCY_COMPLETED,
                now,
                now,
                now.plusDays(IDEMPOTENCY_TTL_DAYS)
        ));

        return QuestionAttemptResultResponse.from(attempt, retryAvailable(session, attempt));
    }

    @Transactional(readOnly = true)
    public QuestionAttemptResultResponse getAttemptResult(String userId, String attemptId) {
        QuestionAttempt attempt = questionAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND));
        LearningSession session = learningSessionRepository.findById(attempt.getSessionId())
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND));
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND);
        }
        return QuestionAttemptResultResponse.from(attempt, retryAvailable(session, attempt));
    }

    @Transactional(readOnly = true)
    public PageResponse<QuestionAttemptResultResponse> getQuestionHistory(
            String userId,
            QuestionHistoryQuery query
    ) {
        validateHistoryQuery(query);
        List<String> sessionIds = resolveHistorySessionIds(userId, query.sessionId());
        if (sessionIds.isEmpty()) {
            return new PageResponse<>(List.of(), query.page(), query.size(), 0, 0);
        }

        Specification<QuestionAttempt> specification =
                (root, criteriaQuery, criteriaBuilder) ->
                        root.get("sessionId").in(sessionIds);
        if (query.questionId() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("questionId"), query.questionId()));
        }
        if (query.wordId() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("wordId"), query.wordId()));
        }
        if (query.status() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("status"), query.status()));
        }

        Pageable pageable = PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<QuestionAttempt> attempts =
                questionAttemptRepository.findAll(specification, pageable);
        return PageResponse.of(
                attempts.getContent().stream()
                        .map(QuestionAttemptResultResponse::from)
                        .toList(),
                attempts
        );
    }

    @Transactional
    public QuestionAttemptResultResponse cancelQuestion(String userId, String attemptId) {
        QuestionAttempt attempt = questionAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND));
        LearningSession session = learningSessionRepository.findById(attempt.getSessionId())
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND));
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.QUESTION_ATTEMPT_NOT_FOUND);
        }
        if (attempt.getStatus() != QuestionAttemptStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE, "当前答题记录不可取消");
        }

        LocalDateTime now = nowUtc();
        long duration = attempt.getStartedAt() == null
                ? 0
                : Math.max(0, Duration.between(attempt.getStartedAt(), now).toMillis());
        attempt.markAbandoned(duration);
        questionAttemptRepository.save(attempt);
        return QuestionAttemptResultResponse.from(attempt);
    }

    private LearningSession resolveSessionForActivity(
            String userId,
            String sessionId,
            LocalDateTime now
    ) {
        LearningSession session;
        if (sessionId == null) {
            session = learningSessionRepository
                    .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
                            userId,
                            CURRENT_SESSION_STATUSES
                    )
                    .orElseThrow(() -> new BusinessException(
                            ErrorCode.LEARN_SESSION_NOT_FOUND,
                            "当前没有进行中的学习单元"
                    ));
        } else {
            session = loadUserSession(userId, sessionId);
        }
        recoveryService.prepareForActivity(session, now);
        return session;
    }

    private LearningSession loadUserSession(String userId, String sessionId) {
        LearningSession session = learningSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND));
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND);
        }
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        return session;
    }

    private SessionRun requireActiveRun(String sessionId) {
        SessionRun run = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(sessionId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LEARN_SESSION_INVALID_STATE,
                        "学习单元没有运行实例"
                ));
        if (run.getStatus() != SessionRunStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_INVALID_STATE, "当前运行实例未处于进行中状态");
        }
        return run;
    }

    private SessionWord requireCurrentSessionWord(String sessionId) {
        return sessionWordRepository
                .findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
                        sessionId,
                        SessionWordStatus.COMPLETED
                )
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.QUESTION_NOT_AVAILABLE,
                        "当前没有待学习的单词"
                ));
    }

    private Question requireActiveQuestion(String questionId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
        if (!ACTIVE_QUESTION_STATUS.equals(question.getStatus())) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_AVAILABLE);
        }
        return question;
    }

    private QuestionHandler requireHandler(QuestionType questionType) {
        QuestionHandler handler = handlers.get(questionType);
        if (handler == null) {
            throw new BusinessException(
                    ErrorCode.QUESTION_INVALID,
                    "题型尚未实现: " + questionType
            );
        }
        return handler;
    }

    private void startCurrentWordIfNeeded(SessionWord currentWord, LocalDateTime now) {
        if (currentWord.getStatus() == SessionWordStatus.PENDING) {
            currentWord.start(now);
            sessionWordRepository.save(currentWord);
        }
    }

    private void touchSession(LearningSession session, LocalDateTime now) {
        session.touch(now);
        learningSessionRepository.save(session);
    }

    private List<String> resolveHistorySessionIds(String userId, String sessionId) {
        if (sessionId != null) {
            LearningSession session = learningSessionRepository.findById(sessionId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND));
            if (!session.getUserId().equals(userId)) {
                throw new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND);
            }
            return List.of(sessionId);
        }
        return learningSessionRepository.findByUserId(userId).stream()
                .map(LearningSession::getId)
                .toList();
    }

    private void validateHistoryQuery(QuestionHistoryQuery query) {
        if (query.page() < 0) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "page 必须大于等于 0");
        }
        if (query.size() < 1 || query.size() > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "size 必须在 1 到 100 之间");
        }
        if (query.sessionId() != null && query.sessionId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "sessionId 长度不能超过 36");
        }
        if (query.questionId() != null && query.questionId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "questionId 长度不能超过 36");
        }
        if (query.wordId() != null && query.wordId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "wordId 长度不能超过 36");
        }
    }

    private static String hashSubmitRequest(
            String sessionId,
            String sessionRunId,
            String questionId
    ) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    (sessionId + "|" + sessionRunId + "|" + questionId)
                            .getBytes(StandardCharsets.UTF_8)
            );
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 not available", exception);
        }
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }
}
