package com.vocab.learning.application;

import com.vocab.learning.domain.LearningEventType;
import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.SessionRun;
import com.vocab.learning.domain.SessionRunStatus;
import com.vocab.learning.domain.SessionStatus;
import com.vocab.learning.domain.SessionWord;
import com.vocab.learning.dto.LearningEventCommand;
import com.vocab.learning.infrastructure.LearningSessionRepository;
import com.vocab.learning.infrastructure.SessionRunRepository;
import com.vocab.learning.infrastructure.SessionWordRepository;
import com.vocab.question.application.QuestionAttemptAbandonService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 统一处理学习单元的 5 分钟无活动规则和恢复。
 */
@Service
public class LearningSessionRecoveryService {

    private static final Duration INACTIVITY_TIMEOUT = Duration.ofMinutes(5);
    private static final String INACTIVITY_REASON = "INACTIVITY_TIMEOUT";

    private final LearningSessionRepository learningSessionRepository;
    private final SessionRunRepository sessionRunRepository;
    private final SessionWordRepository sessionWordRepository;
    private final LearningEventService learningEventService;
    private final QuestionAttemptAbandonService questionAttemptAbandonService;

    public LearningSessionRecoveryService(
            LearningSessionRepository learningSessionRepository,
            SessionRunRepository sessionRunRepository,
            SessionWordRepository sessionWordRepository,
            LearningEventService learningEventService,
            QuestionAttemptAbandonService questionAttemptAbandonService
    ) {
        this.learningSessionRepository = learningSessionRepository;
        this.sessionRunRepository = sessionRunRepository;
        this.sessionWordRepository = sessionWordRepository;
        this.learningEventService = learningEventService;
        this.questionAttemptAbandonService = questionAttemptAbandonService;
    }

    /**
     * 只检查是否超过 5 分钟；超时则结束旧运行实例并创建新的运行实例。
     */
    @Transactional
    public RecoveryResult checkTimeout(LearningSession session, LocalDateTime now) {
        if (session.getStatus() == SessionStatus.COMPLETED) {
            return RecoveryResult.none();
        }
        LocalDateTime lastActiveAt = session.getLastActiveAt();
        if (lastActiveAt != null
                && Duration.between(lastActiveAt, now).compareTo(INACTIVITY_TIMEOUT) <= 0) {
            return RecoveryResult.none();
        }

        SessionRun latestRun = sessionRunRepository
                .findFirstBySessionIdOrderByRunNumberDesc(session.getId())
                .orElse(null);
        String previousRunId = latestRun == null ? null : latestRun.getId();
        if (latestRun != null && latestRun.getStatus() != SessionRunStatus.COMPLETED) {
            latestRun.finish(SessionRunStatus.INTERRUPTED, now);
            sessionRunRepository.save(latestRun);
        }

        int runNumber = latestRun == null ? 1 : latestRun.getRunNumber() + 1;
        SessionRun newRun = new SessionRun(
                UUID.randomUUID().toString(),
                session.getId(),
                runNumber,
                SessionRunStatus.ACTIVE,
                now,
                INACTIVITY_REASON,
                now
        );
        sessionRunRepository.save(newRun);

        List<SessionWord> words = sessionWordRepository
                .findBySessionIdOrderBySequenceNoAsc(session.getId());
        words.forEach(SessionWord::reset);
        sessionWordRepository.saveAll(words);

        session.reactivate(now);
        learningSessionRepository.save(session);

        if (previousRunId != null) {
            questionAttemptAbandonService.abandonInProgressAttempts(previousRunId);
        }

        Map<String, Object> eventData = new HashMap<>();
        eventData.put("source", "inactivity_timeout");
        eventData.put("reason", INACTIVITY_REASON);
        if (previousRunId != null) {
            eventData.put("previousRunId", previousRunId);
        }
        learningEventService.recordSessionRestart(new LearningEventCommand(
                session.getUserId(),
                LearningEventType.SESSION_RESTART,
                session.getId(),
                newRun.getId(),
                null,
                eventData
        ));

        return new RecoveryResult(true, false);
    }

    /**
     * 学习动作前调用：超时则重启，未超时但处于暂停/退出状态则恢复原进度。
     */
    @Transactional
    public RecoveryResult prepareForActivity(LearningSession session, LocalDateTime now) {
        if (session.getStatus() == SessionStatus.COMPLETED) {
            return RecoveryResult.none();
        }
        RecoveryResult timeoutResult = checkTimeout(session, now);
        if (timeoutResult.restarted()) {
            return timeoutResult;
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            session.reactivate(now);
            learningSessionRepository.save(session);
            return new RecoveryResult(false, true);
        }
        return RecoveryResult.none();
    }

    public record RecoveryResult(boolean restarted, boolean resumed) {

        public static RecoveryResult none() {
            return new RecoveryResult(false, false);
        }
    }
}
