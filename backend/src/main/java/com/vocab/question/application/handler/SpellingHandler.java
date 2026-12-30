package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class SpellingHandler implements QuestionHandler {

    @Override
    public QuestionType getType() {
        return QuestionType.SPELLING;
    }

    @Override
    public void validate(Question question) {
        Map<String, Object> content = question.getQuestionContent();
        Map<String, Object> correctAnswer = question.getCorrectAnswer();
        if (content == null || correctAnswer == null) {
            throw invalidQuestion("拼写题缺少题目内容或正确答案");
        }
        Object answerObject = correctAnswer.get("answer");
        if (!(answerObject instanceof String answer) || answer.isBlank()) {
            throw invalidQuestion("拼写题缺少正确答案");
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !submitted.containsKey("answer")) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 answer");
        }
        Object answerObject = submitted.get("answer");
        if (!(answerObject instanceof String submittedAnswer)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "answer 必须是字符串");
        }
        Object correctObject = question.getCorrectAnswer().get("answer");
        if (!(correctObject instanceof String correctAnswer)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "拼写题缺少正确答案");
        }

        String normalizedAnswer = normalize(submittedAnswer);
        String normalizedCorrect = normalize(correctAnswer);
        Map<String, Object> details = new HashMap<>();
        details.put("answer", normalizedAnswer);
        details.put("correctAnswer", normalizedCorrect);

        if (normalizedAnswer.isBlank()) {
            return new QuestionResult(
                    false,
                    BigDecimal.ZERO.setScale(4),
                    "EMPTY_ANSWER",
                    details
            );
        }
        if (normalizedAnswer.equals(normalizedCorrect)) {
            return new QuestionResult(
                    true,
                    BigDecimal.ONE.setScale(4),
                    null,
                    details
            );
        }

        int editDistance = levenshtein(normalizedAnswer, normalizedCorrect);
        int maxLength = Math.max(normalizedAnswer.length(), normalizedCorrect.length());
        BigDecimal completionRate = maxLength == 0
                ? BigDecimal.ONE.setScale(4)
                : BigDecimal.valueOf(maxLength - editDistance)
                        .divide(BigDecimal.valueOf(maxLength), 4, RoundingMode.HALF_UP);
        if (completionRate.compareTo(BigDecimal.ZERO) < 0) {
            completionRate = BigDecimal.ZERO.setScale(4);
        } else if (completionRate.compareTo(BigDecimal.ONE) > 0) {
            completionRate = BigDecimal.ONE.setScale(4);
        }
        details.put("editDistance", editDistance);

        String errorType;
        if (normalizedAnswer.length() < normalizedCorrect.length()
                && normalizedCorrect.startsWith(normalizedAnswer)) {
            errorType = "MISSING_LETTERS";
        } else if (normalizedAnswer.length() > normalizedCorrect.length()
                && normalizedAnswer.startsWith(normalizedCorrect)) {
            errorType = "EXTRA_LETTERS";
        } else {
            errorType = "SPELLING_ERROR";
        }
        return new QuestionResult(
                false,
                completionRate,
                errorType,
                details
        );
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static int levenshtein(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= left.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int substitutionCost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(
                        Math.min(current[j - 1] + 1, previous[j] + 1),
                        previous[j - 1] + substitutionCost
                );
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
