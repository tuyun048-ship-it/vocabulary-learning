package com.vocab.learning.application;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.result.PageResponse;
import com.vocab.learning.domain.LearningEvent;
import com.vocab.learning.domain.LearningEventType;
import com.vocab.learning.domain.LearningSession;
import com.vocab.learning.domain.SessionRun;
import com.vocab.learning.dto.LearningEventCommand;
import com.vocab.learning.dto.LearningEventQuery;
import com.vocab.learning.dto.LearningEventResponse;
import com.vocab.learning.infrastructure.LearningEventRepository;
import com.vocab.learning.infrastructure.LearningSessionRepository;
import com.vocab.learning.infrastructure.SessionRunRepository;
import com.vocab.vocabulary.infrastructure.WordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class LearningEventService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String VALIDITY_VALID = "VALID";

    private final LearningEventRepository learningEventRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final SessionRunRepository sessionRunRepository;
    private final WordRepository wordRepository;

    public LearningEventService(
            LearningEventRepository learningEventRepository,
            LearningSessionRepository learningSessionRepository,
            SessionRunRepository sessionRunRepository,
            WordRepository wordRepository
    ) {
        this.learningEventRepository = learningEventRepository;
        this.learningSessionRepository = learningSessionRepository;
        this.sessionRunRepository = sessionRunRepository;
        this.wordRepository = wordRepository;
    }

    @Transactional
    public LearningEventResponse recordEvent(LearningEventCommand command) {
        validateCommand(command);

        LocalDateTime now = nowUtc();
        LearningEvent event = new LearningEvent(
                UUID.randomUUID().toString(),
                command.userId(),
                command.sessionId(),
                command.sessionRunId(),
                command.wordId(),
                command.eventType(),
                now,
                command.eventData(),
                VALIDITY_VALID,
                now
        );
        return LearningEventResponse.from(learningEventRepository.save(event));
    }

    @Transactional
    public LearningEventResponse recordWordView(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.WORD_VIEW));
    }

    @Transactional
    public LearningEventResponse recordAudioPlay(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.AUDIO_PLAY));
    }

    @Transactional
    public LearningEventResponse recordImageView(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.IMAGE_VIEW));
    }

    @Transactional
    public LearningEventResponse recordHintView(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.HINT_VIEW));
    }

    @Transactional
    public LearningEventResponse recordWordReturn(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.WORD_RETURN));
    }

    @Transactional
    public LearningEventResponse recordSessionExit(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.SESSION_EXIT));
    }

    @Transactional
    public LearningEventResponse recordSessionRestart(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.SESSION_RESTART));
    }

    @Transactional
    public LearningEventResponse recordSessionComplete(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.SESSION_COMPLETE));
    }

    @Transactional
    public LearningEventResponse recordAnswerSubmitted(LearningEventCommand command) {
        return recordEvent(command.withEventType(LearningEventType.ANSWER_SUBMITTED));
    }

    @Transactional(readOnly = true)
    public PageResponse<LearningEventResponse> getLearningEvents(
            String userId,
            LearningEventQuery query
    ) {
        validateQuery(query);

        Pageable pageable = PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))
        );
        Page<LearningEvent> events =
                learningEventRepository.findAll(buildSpecification(userId, query), pageable);
        return PageResponse.of(
                events.getContent().stream().map(LearningEventResponse::from).toList(),
                events
        );
    }

    @Transactional(readOnly = true)
    public LearningEventResponse getLearningEvent(String userId, String eventId) {
        LearningEvent event = learningEventRepository.findByIdAndUserId(eventId, userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.COMMON_RESOURCE_NOT_FOUND,
                        "学习事件不存在"
                ));
        return LearningEventResponse.from(event);
    }

    private void validateCommand(LearningEventCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "事件请求不能为空");
        }
        if (command.userId() == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "userId 不能为空");
        }
        if (command.eventType() == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "eventType 不能为空");
        }
        if (isWordEvent(command.eventType()) && command.wordId() == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "wordId 不能为空");
        }
        if (isSessionEvent(command.eventType()) && command.sessionId() == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "sessionId 不能为空");
        }
        if (command.sessionRunId() != null && command.sessionId() == null) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "提供 sessionRunId 时必须提供 sessionId");
        }

        if (command.sessionId() != null) {
            LearningSession session = learningSessionRepository.findById(command.sessionId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.LEARN_SESSION_NOT_FOUND));
            if (!command.userId().equals(session.getUserId())) {
                throw new BusinessException(ErrorCode.COMMON_RESOURCE_NOT_FOUND, "学习单元不存在");
            }
            if (command.sessionRunId() != null) {
                SessionRun run = sessionRunRepository.findById(command.sessionRunId())
                        .orElseThrow(() -> new BusinessException(
                                ErrorCode.LEARN_SESSION_INVALID_STATE,
                                "学习运行实例不存在"
                        ));
                if (!command.sessionId().equals(run.getSessionId())) {
                    throw new BusinessException(
                            ErrorCode.COMMON_INVALID_PARAM,
                            "sessionRunId 不属于当前学习单元"
                    );
                }
            }
        }

        if (command.wordId() != null && !wordRepository.existsById(command.wordId())) {
            throw new BusinessException(ErrorCode.WORD_NOT_FOUND);
        }
    }

    private void validateQuery(LearningEventQuery query) {
        if (query.page() < 0) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "page 必须大于等于 0");
        }
        if (query.size() < 1 || query.size() > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "size 必须在 1 到 100 之间");
        }
        if (query.sessionId() != null && query.sessionId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "sessionId 长度不能超过 36");
        }
        if (query.sessionRunId() != null && query.sessionRunId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "sessionRunId 长度不能超过 36");
        }
        if (query.wordId() != null && query.wordId().length() > 36) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "wordId 长度不能超过 36");
        }
    }

    private Specification<LearningEvent> buildSpecification(
            String userId,
            LearningEventQuery query
    ) {
        Specification<LearningEvent> specification =
                (root, criteriaQuery, criteriaBuilder) ->
                        criteriaBuilder.equal(root.get("userId"), userId);

        if (query.sessionId() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("sessionId"), query.sessionId()));
        }
        if (query.sessionRunId() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("sessionRunId"), query.sessionRunId()));
        }
        if (query.wordId() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("wordId"), query.wordId()));
        }
        if (query.eventType() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("eventType"), query.eventType()));
        }
        return specification;
    }

    private static boolean isWordEvent(LearningEventType type) {
        return switch (type) {
            case WORD_VIEW, AUDIO_PLAY, IMAGE_VIEW, HINT_VIEW, WORD_RETURN -> true;
            case SESSION_EXIT, SESSION_RESTART, SESSION_COMPLETE, ANSWER_SUBMITTED -> false;
        };
    }

    private static boolean isSessionEvent(LearningEventType type) {
        return switch (type) {
            case SESSION_EXIT, SESSION_RESTART, SESSION_COMPLETE, ANSWER_SUBMITTED -> true;
            case WORD_VIEW, AUDIO_PLAY, IMAGE_VIEW, HINT_VIEW, WORD_RETURN -> false;
        };
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }
}
