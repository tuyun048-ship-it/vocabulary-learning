package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * 中英词汇配对及文字模式听力配对题。
 */
public class MatchingQuestionHandler implements QuestionHandler {

    private final QuestionType type;

    public MatchingQuestionHandler(QuestionType type) {
        this.type = type;
    }

    @Override
    public QuestionType getType() {
        return type;
    }

    @Override
    public void validate(Question question) {
        Map<String, Object> content = question.getQuestionContent();
        Map<String, Object> correct = question.getCorrectAnswer();
        if (content == null || correct == null) {
            throw invalidQuestion("配对题缺少题目内容或正确答案");
        }
        Object pairs = content.get("pairs");
        if (!(pairs instanceof java.util.List<?> list) || list.size() < 2) {
            throw invalidQuestion("配对题至少需要两组词义");
        }
        Object matches = correct.get("matches");
        if (!(matches instanceof Map<?, ?> map) || map.size() != list.size()) {
            throw invalidQuestion("配对题正确答案数量不匹配");
        }
        for (Object pair : list) {
            if (!(pair instanceof Map<?, ?> pairMap)
                    || !(pairMap.get("left") instanceof String left)
                    || !(pairMap.get("right") instanceof String right)
                    || left.isBlank()
                    || right.isBlank()) {
                throw invalidQuestion("配对项必须包含 left 和 right");
            }
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !(submitted.get("matches") instanceof Map<?, ?> submittedMatches)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 matches");
        }
        Object correctObject = question.getCorrectAnswer().get("matches");
        if (!(correctObject instanceof Map<?, ?> correctMatches)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "配对题缺少正确答案");
        }
        int matched = 0;
        for (Map.Entry<?, ?> entry : correctMatches.entrySet()) {
            Object submittedValue = submittedMatches.get(entry.getKey());
            if (submittedValue instanceof String value
                    && value.trim().equalsIgnoreCase(String.valueOf(entry.getValue()).trim())) {
                matched++;
            }
        }
        BigDecimal completionRate = correctMatches.isEmpty()
                ? BigDecimal.ONE.setScale(4)
                : BigDecimal.valueOf(matched)
                .divide(BigDecimal.valueOf(correctMatches.size()), 4, RoundingMode.HALF_UP);
        Map<String, Object> details = new HashMap<>();
        details.put("matched", matched);
        details.put("total", correctMatches.size());
        if (matched == correctMatches.size()) {
            return new QuestionResult(true, BigDecimal.ONE.setScale(4), null, details);
        }
        return new QuestionResult(false, completionRate, "WRONG_MATCH", details);
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
