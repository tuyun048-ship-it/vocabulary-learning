package com.vocab.question.application;

import com.vocab.question.domain.QuestionAttempt;
import com.vocab.question.domain.QuestionAttemptStatus;
import com.vocab.question.infrastructure.QuestionAttemptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class QuestionAttemptAbandonService {

    private final QuestionAttemptRepository questionAttemptRepository;

    public QuestionAttemptAbandonService(QuestionAttemptRepository questionAttemptRepository) {
        this.questionAttemptRepository = questionAttemptRepository;
    }

    @Transactional
    public void abandonInProgressAttempts(String sessionRunId) {
        if (sessionRunId == null) {
            return;
        }
        List<QuestionAttempt> attempts = questionAttemptRepository
                .findBySessionRunIdAndStatus(sessionRunId, QuestionAttemptStatus.IN_PROGRESS);
        if (attempts.isEmpty()) {
            return;
        }
        LocalDateTime now = nowUtc();
        for (QuestionAttempt attempt : attempts) {
            long duration = attempt.getStartedAt() == null
                    ? 0
                    : Math.max(0, Duration.between(attempt.getStartedAt(), now).toMillis());
            attempt.markAbandoned(duration);
        }
        questionAttemptRepository.saveAll(attempts);
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }
}
