package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MultipleChoiceHandler implements QuestionHandler {

    @Override
    public QuestionType getType() {
        return QuestionType.MULTIPLE_CHOICE;
    }

    @Override
    public void validate(Question question) {
        Map<String, Object> content = question.getQuestionContent();
        Map<String, Object> correctAnswer = question.getCorrectAnswer();
        if (content == null || correctAnswer == null) {
            throw invalidQuestion("选择题缺少题目内容或正确答案");
        }
        Object optionsObject = content.get("options");
        if (!(optionsObject instanceof List<?> options) || options.size() < 2) {
            throw invalidQuestion("选择题至少需要两个选项");
        }
        List<String> optionTexts = new ArrayList<>();
        for (Object option : options) {
            if (!(option instanceof String text) || text.isBlank()) {
                throw invalidQuestion("选择题选项必须是非空字符串");
            }
            optionTexts.add(text);
        }
        Object correctOption = correctAnswer.get("selectedOption");
        if (!(correctOption instanceof String correctText) || correctText.isBlank()) {
            throw invalidQuestion("选择题缺少正确答案");
        }
        if (!optionTexts.contains(correctText)) {
            throw invalidQuestion("选择题正确答案不在选项中");
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !submitted.containsKey("selectedOption")) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 selectedOption");
        }
        Object selectedObject = submitted.get("selectedOption");
        if (!(selectedObject instanceof String selectedOption)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "selectedOption 必须是字符串");
        }
        Object correctObject = question.getCorrectAnswer().get("selectedOption");
        if (!(correctObject instanceof String correctOption)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "选择题缺少正确答案");
        }

        String normalizedSelected = selectedOption.trim();
        String normalizedCorrect = correctOption.trim();
        Map<String, Object> details = new HashMap<>();
        details.put("selectedOption", normalizedSelected);
        details.put("correctOption", normalizedCorrect);

        if (normalizedSelected.isBlank()) {
            return new QuestionResult(
                    false,
                    BigDecimal.ZERO.setScale(4),
                    "EMPTY_ANSWER",
                    details
            );
        }
        if (normalizedSelected.equalsIgnoreCase(normalizedCorrect)) {
            return new QuestionResult(
                    true,
                    BigDecimal.ONE.setScale(4),
                    null,
                    details
            );
        }
        return new QuestionResult(
                false,
                BigDecimal.ZERO.setScale(4),
                "WRONG_OPTION",
                details
        );
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
