package com.vocab.learning.application;

import com.vocab.learning.domain.RelationBuffer;
import com.vocab.learning.domain.RelationDrop;
import com.vocab.learning.domain.RelationDropStatus;
import com.vocab.learning.domain.WordRelationMember;
import com.vocab.learning.infrastructure.RelationBufferRepository;
import com.vocab.learning.infrastructure.RelationDropRepository;
import com.vocab.learning.infrastructure.WordRelationMemberRepository;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import com.vocab.question.infrastructure.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 文档中的 3 词关系缓冲：相关词进入缓冲，满 3 个掉落综合题；
 * 答对移出当前词，答错保留当前词。
 */
@Service
public class RelationDropService {

    private static final Set<QuestionType> DROP_TYPES = EnumSet.of(
            QuestionType.WORD_MATCHING,
            QuestionType.WORD_MATCHING_LISTENING,
            QuestionType.MEANING_CHOICE,
            QuestionType.CONTEXT_FILL,
            QuestionType.GRAMMAR,
            QuestionType.DIALOGUE_COMPLETION,
            QuestionType.SENTENCE_TRANSLATION,
            QuestionType.WORD_BLOCK_ORDERING,
            QuestionType.LISTENING,
            QuestionType.SENTENCE_INPUT
    );

    private final WordRelationMemberRepository memberRepository;
    private final RelationBufferRepository bufferRepository;
    private final RelationDropRepository dropRepository;
    private final QuestionRepository questionRepository;

    public RelationDropService(
            WordRelationMemberRepository memberRepository,
            RelationBufferRepository bufferRepository,
            RelationDropRepository dropRepository,
            QuestionRepository questionRepository
    ) {
        this.memberRepository = memberRepository;
        this.bufferRepository = bufferRepository;
        this.dropRepository = dropRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Question> findPendingQuestion(
            String userId,
            String sessionId,
            String wordId
    ) {
        return dropRepository
                .findFirstByUserIdAndSessionIdAndTargetWordIdAndStatusOrderByCreatedAtDesc(
                        userId,
                        sessionId,
                        wordId,
                        RelationDropStatus.PENDING
                )
                .flatMap(drop -> questionRepository.findById(drop.getQuestionId()));
    }

    /**
     * 当前词的基础题已经全部完成时调用。返回需要立即掉落的关系题。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<Question> triggerDrop(
            String userId,
            String sessionId,
            String wordId,
            LocalDateTime now
    ) {
        for (WordRelationMember member : memberRepository.findByWordId(wordId)) {
            String groupId = member.getGroupId();
            Optional<RelationBuffer> existing = bufferRepository
                    .findByUserIdAndGroupIdAndWordId(userId, groupId, wordId);
            boolean newlyActive = false;
            if (existing.isEmpty()) {
                bufferRepository.save(new RelationBuffer(
                        UUID.randomUUID().toString(),
                        userId,
                        groupId,
                        wordId,
                        now
                ));
                newlyActive = true;
            } else if (!existing.get().isActive()) {
                existing.get().reactivate(now);
                bufferRepository.save(existing.get());
                newlyActive = true;
            }
            if (!newlyActive) {
                continue;
            }
            long activeCount = bufferRepository
                    .countByUserIdAndGroupIdAndActiveTrue(userId, groupId);
            if (activeCount < 3 || dropRepository.existsByUserIdAndGroupId(userId, groupId)) {
                continue;
            }
            Optional<Question> dropQuestion = pickDropQuestion(wordId);
            if (dropQuestion.isEmpty()) {
                continue;
            }
            dropRepository.save(new RelationDrop(
                    UUID.randomUUID().toString(),
                    userId,
                    sessionId,
                    groupId,
                    wordId,
                    dropQuestion.get().getId(),
                    now
            ));
            return dropQuestion;
        }
        return Optional.empty();
    }

    @Transactional
    public void recordResult(
            String userId,
            String sessionId,
            String questionId,
            boolean correct,
            LocalDateTime now
    ) {
        Optional<RelationDrop> drop = dropRepository
                .findFirstByUserIdAndSessionIdAndQuestionIdAndStatusInOrderByCreatedAtDesc(
                        userId,
                        sessionId,
                        questionId,
                        List.of(RelationDropStatus.PENDING, RelationDropStatus.WRONG)
                );
        if (drop.isEmpty()) {
            return;
        }
        RelationDrop current = drop.get();
        if (correct) {
            current.markCorrect(now);
            dropRepository.save(current);
            bufferRepository
                    .findByUserIdAndGroupIdAndWordId(
                            userId,
                            current.getGroupId(),
                            current.getTargetWordId()
                    )
                    .ifPresent(buffer -> {
                        buffer.deactivate(now);
                        bufferRepository.save(buffer);
                    });
        } else {
            current.markWrong(now);
            dropRepository.save(current);
        }
    }

    private Optional<Question> pickDropQuestion(String wordId) {
        List<Question> questions = questionRepository
                .findByWordIdAndStatusOrderByDifficultyLevelAscIdAsc(wordId, "ACTIVE")
                .stream()
                .filter(question -> DROP_TYPES.contains(question.getQuestionType()))
                .toList();
        if (questions.isEmpty()) {
            return Optional.empty();
        }
        Collections.shuffle(questions);
        return Optional.of(questions.get(0));
    }
}
