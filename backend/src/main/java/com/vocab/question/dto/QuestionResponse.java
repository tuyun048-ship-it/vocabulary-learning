package com.vocab.question.dto;

import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import com.vocab.question.domain.TargetAbility;

import java.util.Map;

public record QuestionResponse(
        String id,
        String wordId,
        String senseId,
        QuestionType questionType,
        TargetAbility targetAbility,
        Integer difficultyLevel,
        Map<String, Object> questionContent,
        Integer contentVersion,
        String status
) {

    public static QuestionResponse from(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getWordId(),
                question.getSenseId(),
                question.getQuestionType(),
                question.getTargetAbility(),
                question.getDifficultyLevel() == null
                        ? null
                        : question.getDifficultyLevel().intValue(),
                question.getQuestionContent(),
                question.getContentVersion(),
                question.getStatus()
        );
    }
}
