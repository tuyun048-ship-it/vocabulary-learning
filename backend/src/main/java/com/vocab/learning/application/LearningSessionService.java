package com.vocab.learning.application;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.idempotency.IdempotencyRecord;
import com.vocab.common.idempotency.IdempotencyRecordRepository;
import com.vocab.learning.domain.LearningEventType;
import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.SessionPhase;
import com.vocab.learning.domain.SessionRun;
import com.vocab.learning.domain.SessionRunStatus;
import com.vocab.learning.domain.SessionStatus;
import com.vocab.learning.domain.SessionType;
import com.vocab.learning.domain.SessionWord;
import com.vocab.learning.domain.SessionWordStatus;
import com.vocab.learning.domain.UserWord;
import com.vocab.learning.domain.UserWordStatus;
import com.vocab.learning.dto.CurrentWordResponse;
import com.vocab.learning.dto.LearningEventCommand;
import com.vocab.learning.dto.SessionDetailResponse;
import com.vocab.learning.dto.SessionProgressResponse;
import com.vocab.learning.dto.SessionRunResponse;
import com.vocab.learning.dto.SessionWordResponse;
import com.vocab.learning.infrastructure.LearningSessionRepository;
import com.vocab.learning.infrastructure.SessionRunRepository;
import com.vocab.learning.infrastructure.SessionWordRepository;
import com.vocab.learning.infrastructure.UserWordRepository;
import com.vocab.question.application.QuestionAttemptAbandonService;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.infrastructure.QuestionAttemptRepository;
import com.vocab.question.infrastructure.QuestionRepository;
import com.vocab.settings.application.SettingsService;
import com.vocab.vocabulary.application.VocabularyService;
import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.dto.WordDetailResponse;
import com.vocab.vocabulary.dto.WordListItemResponse;
import com.vocab.vocabulary.infrastructure.WordRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LearningSessionService {

    private static final String ACTIVE_WORD_STATUS = "ACTIVE";
    private static final String IDEMPOTENCY_COMPLETE = "COMPLETE_SESSION";
    private static final String IDEMPOTENCY_EXIT = "EXIT_SESSION";
    private static final String IDEMPOTENCY_RESTART = "RESTART_SESSION";
    private static final String IDEMPOTENCY_COMPLETED = "COMPLETED";
    private static final long IDEMPOTENCY_TTL_DAYS = 1;
    private static final List<SessionStatus> CURRENT_SESSION_STATUSES =
            List.of(SessionStatus.ACTIVE, SessionStatus.PAUSED, SessionStatus.EXITED);

    private final LearningSessionRepository learningSessionRepository;
    private final SessionRunRepository sessionRunRepository;
    private final SessionWordRepository sessionWordRepository;
    private final UserWordRepository userWordRepository;
    private final WordRepository wordRepository;
    private final VocabularyService vocabularyService;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final LearningEventService learningEventService;
    private final LearningSessionRecoveryService recoveryService;
    private final QuestionAttemptAbandonService questionAttemptAbandonService;
    private final QuestionAttemptRepository questionAttemptRepository;
    private final QuestionRepository questionRepository;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final SettingsService settingsService;

    public LearningSessionService(
            LearningSessionRepository learningSessionRepository,
            SessionRunRepository sessionRunRepository,
            SessionWordRepository sessionWordRepository,
            UserWordRepository userWordRepository,
            WordRepository wordRepository,
            VocabularyService vocabularyService,
            IdempotencyRecordRepository idempotencyRecordRepository,
            LearningEventService learningEventService,
            LearningSessionRecoveryService recoveryService,
            QuestionAttemptAbandonService questionAttemptAbandonService,
            QuestionAttemptRepository questionAttemptRepository,
            QuestionRepository questionRepository,
            ApplicationEventPublisher applicationEventPublisher,
            SettingsService settingsService
    ) {
        this.learningSessionRepository = learningSessionRepository;
        this.sessionRunRepository = sessionRunRepository;
        this.sessionWordRepository = sessionWordRepository;
        this.userWordRepository = userWordRepository;
        this.wordRepository = wordRepository;
        this.vocabularyService = vocabularyService;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.learningEventService = learningEventService;
        this.recoveryService = recoveryService;
        this.questionAttemptAbandonService = questionAttemptAbandonService;
        this.questionAttemptRepository = questionAttemptRepository;
        this.questionRepository = questionRepository;
        this.applicationEventPublisher = applicationEventPublisher;
        this.settingsService = settingsService;
    }

    @Transactional
    public SessionDetailResponse startFirstLearning(String userId) {
        ensureNoCurrentSession(userId);
        LocalDateTime now = nowUtc();

        List<Word> activeWords =
                wordRepository.findByStatusOrderByDifficultyLevelAscSpellingAsc(ACTIVE_WORD_STATUS);
        Set<String> knownWordIds = userWordRepository.findByUserId(userId).stream()
                .map(UserWord::getWordId)
                .collect(Collectors.toSet());
        List<Word> selectedWords = activeWords.stream()
                .filter(word -> !knownWordIds.contains(word.getId()))
                .limit(settingsService.getLearningWordLimit(userId))
                .toList();
        if (selectedWords.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_STATE_CONFLICT, "没有可学习的新单词");
        }

        return createSession(userId, SessionType.FIRST_LEARNING, selectedWords, now);
    }

    @Transactional
    public SessionDetailResponse startReviewSession(String userId) {
        ensureNoCurrentSession(userId);
        LocalDateTime now = nowUtc();

        List<UserWord> userWords =
                userWordRepository.findByUserIdOrderByLastSeenAtAscCreatedAtAsc(userId);
        if (userWords.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_STATE_CONFLICT, "没有可复习的单词");
        }
        List<UserWord> selectedUserWords = userWords.stream()
                .limit(settingsService.getReviewWordLimit(userId))
                .toList();
        Map<String, Word> wordsById = wordRepository.findAllById(
                        selectedUserWords.stream().map(UserWord::getWordId).toList()
                ).stream()
                .collect(Collectors.toMap(Word::getId, Function.identity()));
        List<Word> selectedWords = selectedUserWords.stream()
                .map(userWord -> wordsById.get(userWord.getWordId()))
                .filter(Objects::nonNull)
                .toList();
        if (selectedWords.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_STATE_CONFLICT, "没有可复习的单词");
        }

        return createSession(userId, SessionType.REVIEW, selectedWords, now);
    }

    @Transactional
    public SessionDetailResponse getCurrentSession(String userId) {
        LearningSession session = learningSessionRepository
                .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(userId, CURRENT_SESSION_STATUSES)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LEARN_SESSION_NOT_FOUND,
                        "当前没有进行中的学习单元"
                ));
        recoveryService.checkTimeout(session, nowUtc());
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse getSessionDetail(String sessionId) {
        LearningSession session = requireSession(sessionId);
        recoveryService.checkTimeout(session, nowUtc());
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse startRemedial(String userId, String sessionId) {
        LearningSession session = requireSessionForUser(userId, sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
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
                    "当前学习单元状态不允许进入错题回炉"
            );
        }
        if (session.getPhase() == SessionPhase.REMEDIAL) {
            return buildSessionDetail(session);
        }
        long incompleteWords = sessionWordRepository.countBySessionIdAndStatusNot(
                sessionId,
                SessionWordStatus.COMPLETED
        );
        if (incompleteWords > 0) {
            throw new BusinessException(
                    ErrorCode.LEARN_WORD_NOT_COMPLETED,
                    "当前单元还没有完成全部单词"
            );
        }

        SessionRun run = requireActiveRun(sessionId);
        Map<String, QuestionAttempt> latestAttempts = new HashMap<>();
        for (QuestionAttempt attempt : questionAttemptRepository
                .findBySessionRunIdOrderByCreatedAtDesc(run.getId())) {
            latestAttempts.putIfAbsent(attempt.getQuestionId(), attempt);
        }

        for (SessionWord sessionWord : sessionWordRepository
                .findBySessionIdOrderBySequenceNoAsc(sessionId)) {
            boolean hasWrongQuestion = questionRepository
                    .findByWordIdAndStatusOrderByDifficultyLevelAscIdAsc(
                            sessionWord.getWordId(),
                            ACTIVE_WORD_STATUS
                    )
                    .stream()
                    .map(question -> latestAttempts.get(question.getId()))
                    .anyMatch(attempt -> attempt != null
                            && attempt.getStatus() == QuestionAttemptStatus.SUBMITTED
                            && Boolean.FALSE.equals(attempt.getIsCorrect()));
            if (hasWrongQuestion) {
                sessionWord.reset();
                sessionWordRepository.save(sessionWord);
            }
        }

        session.startRemedial();
        session.touch(now);
        learningSessionRepository.save(session);
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionProgressResponse getSessionProgress(String sessionId) {
        LearningSession session = requireSession(sessionId);
        recoveryService.checkTimeout(session, nowUtc());
        return buildProgress(session);
    }

    @Transactional
    public CurrentWordResponse getCurrentSessionWord(String sessionId) {
        LearningSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        LocalDateTime now = nowUtc();
        recoveryService.prepareForActivity(session, now);
        SessionRun run = requireActiveRun(sessionId);
        SessionWord currentWord = sessionWordRepository
                .findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
                        sessionId,
                        SessionWordStatus.COMPLETED
                )
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LEARN_SESSION_INVALID_STATE,
                        "所有单词已完成，请完成学习单元"
                ));

        if (currentWord.getStatus() == SessionWordStatus.PENDING) {
            currentWord.start(now);
            sessionWordRepository.save(currentWord);
        }
        session.touch(now);
        learningSessionRepository.save(session);

        WordDetailResponse word = vocabularyService.getWordDetail(currentWord.getWordId());
        return new CurrentWordResponse(
                sessionId,
                run.getId(),
                currentWord.getId(),
                currentWord.getSequenceNo(),
                currentWord.getStatus(),
                word
        );
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = SessionRestartRequiredException.class)
    public SessionProgressResponse completeCurrentWord(String sessionId, String wordId) {
        LearningSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        LocalDateTime now = nowUtc();
        LearningSessionRecoveryService.RecoveryResult recovery =
                recoveryService.checkTimeout(session, now);
        if (recovery.restarted()) {
            throw new SessionRestartRequiredException(
                    "学习单元因超过 5 分钟未活动已重新开始，请重新获取当前单词"
            );
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.LEARN_SESSION_INVALID_STATE,
                    "当前学习单元状态不允许完成单词"
            );
        }
        SessionRun run = requireActiveRun(sessionId);
        SessionWord currentWord = sessionWordRepository
                .findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
                        sessionId,
                        SessionWordStatus.COMPLETED
                )
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LEARN_SESSION_INVALID_STATE,
                        "所有单词已完成，请完成学习单元"
                ));
        if (!currentWord.getWordId().equals(wordId)) {
            throw new BusinessException(ErrorCode.LEARN_WORD_NOT_CURRENT);
        }

        currentWord.complete(now);
        sessionWordRepository.save(currentWord);

        UserWord userWord = userWordRepository
                .findByUserIdAndWordId(session.getUserId(), wordId)
                .orElseGet(() -> new UserWord(
                        UUID.randomUUID().toString(),
                        session.getUserId(),
                        wordId,
                        UserWordStatus.LEARNING,
                        now
                ));
        UserWordStatus completedStatus = session.getSessionType() == SessionType.FIRST_LEARNING
                ? UserWordStatus.LEARNED
                : UserWordStatus.REVIEWED;
        userWord.completeSession(completedStatus, now);
        userWordRepository.save(userWord);

        session.touch(now);
        learningSessionRepository.save(session);
        return buildProgress(session, run);
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = SessionRestartRequiredException.class)
    public SessionDetailResponse completeSession(String sessionId, String idempotencyKey) {
        Optional<SessionDetailResponse> replay =
                replaySessionResponse(IDEMPOTENCY_COMPLETE, idempotencyKey, sessionId);
        if (replay.isPresent()) {
            return replay.get();
        }

        LearningSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        LocalDateTime now = nowUtc();
        LearningSessionRecoveryService.RecoveryResult recovery =
                recoveryService.checkTimeout(session, now);
        if (recovery.restarted()) {
            throw new SessionRestartRequiredException(
                    "学习单元因超过 5 分钟未活动已重新开始，请重新获取当前单元"
            );
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_INVALID_STATE, "当前学习单元状态不允许完成");
        }
        long incompleteWords = sessionWordRepository.countBySessionIdAndStatusNot(
                sessionId,
                SessionWordStatus.COMPLETED
        );
        if (incompleteWords > 0) {
            throw new BusinessException(
                    ErrorCode.LEARN_WORD_NOT_COMPLETED,
                    "还有 " + incompleteWords + " 个单词未完成"
            );
        }

        session.markCompleted(now);
        learningSessionRepository.save(session);
        SessionRun run = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(sessionId)
                .orElse(null);
        if (run != null && run.getStatus() == SessionRunStatus.ACTIVE) {
            run.finish(SessionRunStatus.COMPLETED, now);
            sessionRunRepository.save(run);
        }
        if (run != null) {
            questionAttemptAbandonService.abandonInProgressAttempts(run.getId());
        }
        saveIdempotencyRecord(IDEMPOTENCY_COMPLETE, idempotencyKey, sessionId, now);
        learningEventService.recordSessionComplete(new LearningEventCommand(
                session.getUserId(),
                LearningEventType.SESSION_COMPLETE,
                sessionId,
                run == null ? null : run.getId(),
                null,
                Map.of("source", "learning_session")
        ));
        applicationEventPublisher.publishEvent(
                new SessionCompletedEvent(session.getUserId(), sessionId, session.getSessionType())
        );
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse exitSession(String sessionId, String idempotencyKey) {
        Optional<SessionDetailResponse> replay =
                replaySessionResponse(IDEMPOTENCY_EXIT, idempotencyKey, sessionId);
        if (replay.isPresent()) {
            return replay.get();
        }

        LearningSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.EXITED) {
            return buildSessionDetail(session);
        }
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        if (session.getStatus() != SessionStatus.ACTIVE
                && session.getStatus() != SessionStatus.PAUSED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_INVALID_STATE);
        }

        LocalDateTime now = nowUtc();
        recoveryService.checkTimeout(session, now);
        session.markExited(now);
        learningSessionRepository.save(session);
        SessionRun run = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(sessionId)
                .orElse(null);
        if (run != null) {
            questionAttemptAbandonService.abandonInProgressAttempts(run.getId());
        }
        SessionWord currentWord = sessionWordRepository
                .findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
                        sessionId,
                        SessionWordStatus.COMPLETED
                )
                .orElse(null);
        saveIdempotencyRecord(IDEMPOTENCY_EXIT, idempotencyKey, sessionId, now);
        learningEventService.recordSessionExit(new LearningEventCommand(
                session.getUserId(),
                LearningEventType.SESSION_EXIT,
                sessionId,
                run == null ? null : run.getId(),
                currentWord == null ? null : currentWord.getWordId(),
                Map.of("source", "learning_session")
        ));
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse restartSession(String sessionId, String idempotencyKey, String reason) {
        Optional<SessionDetailResponse> replay =
                replaySessionResponse(IDEMPOTENCY_RESTART, idempotencyKey, sessionId);
        if (replay.isPresent()) {
            return replay.get();
        }

        LearningSession session = requireSession(sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }

        LocalDateTime now = nowUtc();
        SessionRun latestRun = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(sessionId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LEARN_SESSION_INVALID_STATE,
                        "学习单元没有运行实例"
                ));
        if (latestRun.getStatus() != SessionRunStatus.COMPLETED) {
            latestRun.finish(SessionRunStatus.INTERRUPTED, now);
            sessionRunRepository.save(latestRun);
        }
        questionAttemptAbandonService.abandonInProgressAttempts(latestRun.getId());

        String normalizedReason = reason == null || reason.isBlank() ? null : reason.trim();
        SessionRun newRun = new SessionRun(
                UUID.randomUUID().toString(),
                sessionId,
                latestRun.getRunNumber() + 1,
                SessionRunStatus.ACTIVE,
                now,
                normalizedReason,
                now
        );
        sessionRunRepository.save(newRun);

        List<SessionWord> words = sessionWordRepository.findBySessionIdOrderBySequenceNoAsc(sessionId);
        words.forEach(SessionWord::reset);
        sessionWordRepository.saveAll(words);

        session.reactivate(now);
        learningSessionRepository.save(session);
        saveIdempotencyRecord(IDEMPOTENCY_RESTART, idempotencyKey, sessionId, now);

        Map<String, Object> eventData = new HashMap<>();
        eventData.put("source", "learning_session");
        eventData.put("previousRunId", latestRun.getId());
        if (normalizedReason != null) {
            eventData.put("reason", normalizedReason);
        }
        learningEventService.recordSessionRestart(new LearningEventCommand(
                session.getUserId(),
                LearningEventType.SESSION_RESTART,
                sessionId,
                newRun.getId(),
                null,
                eventData
        ));
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse pauseSession(String userId, String sessionId) {
        LearningSession session = requireSessionForUser(userId, sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        if (session.getStatus() == SessionStatus.EXITED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_INVALID_STATE, "已经退出的学习单元不能暂停");
        }
        LocalDateTime now = nowUtc();
        recoveryService.checkTimeout(session, now);
        if (session.getStatus() == SessionStatus.PAUSED) {
            return buildSessionDetail(session);
        }
        session.markPaused(now);
        learningSessionRepository.save(session);
        return buildSessionDetail(session);
    }

    @Transactional
    public SessionDetailResponse resumeSession(String userId, String sessionId) {
        LearningSession session = requireSessionForUser(userId, sessionId);
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_FINISHED);
        }
        recoveryService.prepareForActivity(session, nowUtc());
        return buildSessionDetail(session);
    }

    private SessionDetailResponse createSession(
            String userId,
            SessionType sessionType,
            List<Word> selectedWords,
            LocalDateTime now
    ) {
        String sessionId = UUID.randomUUID().toString();
        LearningSession session = new LearningSession(
                sessionId,
                userId,
                sessionType,
                SessionStatus.ACTIVE,
                now,
                now,
                now,
                now
        );
        learningSessionRepository.save(session);

        SessionRun run = new SessionRun(
                UUID.randomUUID().toString(),
                sessionId,
                1,
                SessionRunStatus.ACTIVE,
                now,
                null,
                now
        );
        sessionRunRepository.save(run);

        Map<String, UserWord> existingUserWords = userWordRepository
                .findByUserIdAndWordIdIn(
                        userId,
                        selectedWords.stream().map(Word::getId).toList()
                )
                .stream()
                .collect(Collectors.toMap(UserWord::getWordId, Function.identity()));

        List<SessionWord> sessionWords = new ArrayList<>();
        List<UserWord> userWordsToSave = new ArrayList<>();
        int sequenceNo = 1;
        for (Word word : selectedWords) {
            sessionWords.add(new SessionWord(
                    UUID.randomUUID().toString(),
                    sessionId,
                    word.getId(),
                    sequenceNo++,
                    SessionWordStatus.PENDING
            ));

            UserWordStatus targetStatus = sessionType == SessionType.FIRST_LEARNING
                    ? UserWordStatus.LEARNING
                    : UserWordStatus.REVIEWING;
            UserWord userWord = existingUserWords.get(word.getId());
            if (userWord == null) {
                userWord = new UserWord(
                        UUID.randomUUID().toString(),
                        userId,
                        word.getId(),
                        targetStatus,
                        now
                );
            } else {
                userWord.startSession(targetStatus, now);
            }
            userWordsToSave.add(userWord);
        }
        sessionWordRepository.saveAll(sessionWords);
        userWordRepository.saveAll(userWordsToSave);
        return buildSessionDetail(session);
    }

    private SessionDetailResponse buildSessionDetail(LearningSession session) {
        List<SessionWord> sessionWords =
                sessionWordRepository.findBySessionIdOrderBySequenceNoAsc(session.getId());
        SessionRun currentRun = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(session.getId())
                .orElse(null);
        Map<String, WordListItemResponse> wordSummaries = vocabularyService.getWordSummaries(
                sessionWords.stream().map(SessionWord::getWordId).toList()
        );
        List<SessionWordResponse> words = sessionWords.stream()
                .map(sessionWord -> SessionWordResponse.from(
                        sessionWord,
                        wordSummaries.get(sessionWord.getWordId())
                ))
                .toList();

        int totalWords = sessionWords.size();
        int completedWords = (int) sessionWords.stream()
                .filter(sessionWord -> sessionWord.getStatus() == SessionWordStatus.COMPLETED)
                .count();
        Integer currentSequenceNo = sessionWords.stream()
                .filter(sessionWord -> sessionWord.getStatus() != SessionWordStatus.COMPLETED)
                .map(SessionWord::getSequenceNo)
                .findFirst()
                .orElse(null);

        return new SessionDetailResponse(
                session.getId(),
                session.getUserId(),
                session.getSessionType(),
                session.getStatus(),
                session.getPhase(),
                toInstant(session.getStartedAt()),
                toInstant(session.getEndedAt()),
                toInstant(session.getLastActiveAt()),
                totalWords,
                completedWords,
                progressPercent(totalWords, completedWords),
                currentSequenceNo,
                currentRun == null ? null : SessionRunResponse.from(currentRun),
                words
        );
    }

    private SessionProgressResponse buildProgress(LearningSession session) {
        SessionRun run = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(session.getId())
                .orElse(null);
        return buildProgress(session, run);
    }

    private SessionProgressResponse buildProgress(LearningSession session, SessionRun run) {
        long totalWords = sessionWordRepository.countBySessionId(session.getId());
        long completedWords = sessionWordRepository.countBySessionIdAndStatus(
                session.getId(),
                SessionWordStatus.COMPLETED
        );
        Integer currentSequenceNo = sessionWordRepository
                .findFirstBySessionIdAndStatusNotOrderBySequenceNoAsc(
                        session.getId(),
                        SessionWordStatus.COMPLETED
                )
                .map(SessionWord::getSequenceNo)
                .orElse(null);

        return new SessionProgressResponse(
                session.getId(),
                run == null ? null : run.getId(),
                session.getSessionType(),
                session.getStatus(),
                (int) totalWords,
                (int) completedWords,
                progressPercent(totalWords, completedWords),
                currentSequenceNo
        );
    }

    private LearningSession requireSession(String sessionId) {
        return learningSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND));
    }

    private LearningSession requireSessionForUser(String userId, String sessionId) {
        LearningSession session = requireSession(sessionId);
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND);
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

    private void ensureNoCurrentSession(String userId) {
        boolean hasCurrentSession = learningSessionRepository
                .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(userId, CURRENT_SESSION_STATUSES)
                .isPresent();
        if (hasCurrentSession) {
            throw new BusinessException(ErrorCode.LEARN_SESSION_ALREADY_ACTIVE);
        }
    }

    private Optional<SessionDetailResponse> replaySessionResponse(
            String requestType,
            String idempotencyKey,
            String sessionId
    ) {
        Optional<IdempotencyRecord> existing =
                idempotencyRecordRepository.findByRequestTypeAndIdempotencyKey(requestType, idempotencyKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        if (!sessionId.equals(existing.get().getRequestHash())) {
            throw new BusinessException(ErrorCode.COMMON_DUPLICATE_REQUEST, "幂等键已用于其他请求");
        }
        return Optional.of(buildSessionDetail(requireSession(sessionId)));
    }

    private void saveIdempotencyRecord(
            String requestType,
            String idempotencyKey,
            String sessionId,
            LocalDateTime now
    ) {
        idempotencyRecordRepository.save(new IdempotencyRecord(
                UUID.randomUUID().toString(),
                idempotencyKey,
                requestType,
                sessionId,
                IDEMPOTENCY_COMPLETED,
                now,
                now,
                now.plusDays(IDEMPOTENCY_TTL_DAYS)
        ));
    }

    private static double progressPercent(long totalWords, long completedWords) {
        if (totalWords == 0) {
            return 0.0;
        }
        return Math.round(completedWords * 10000.0 / totalWords) / 100.0;
    }

    private static Instant toInstant(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }
}
