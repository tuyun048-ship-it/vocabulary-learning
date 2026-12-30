package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 共用选项答案格式的题型：词义选择、上下文选词、情景对话、句子翻译选择。
 */
public class ChoiceQuestionHandler implements QuestionHandler {

    private final QuestionType type;

    public ChoiceQuestionHandler(QuestionType type) {
        this.type = type;
    }

    @Override
    public QuestionType getType() {
        return type;
    }

    @Override
    public void validate(Question question) {
        Map<String, Object> content = question.getQuestionContent();
        Map<String, Object> correctAnswer = question.getCorrectAnswer();
        if (content == null || correctAnswer == null) {
            throw invalidQuestion("题目缺少题目内容或正确答案");
        }
        Object optionsObject = content.get("options");
        if (!(optionsObject instanceof List<?> options) || options.size() < 2) {
            throw invalidQuestion("题目至少需要两个选项");
        }
        List<String> optionTexts = new ArrayList<>();
        for (Object option : options) {
            if (!(option instanceof String text) || text.isBlank()) {
                throw invalidQuestion("选项必须是非空字符串");
            }
            optionTexts.add(text);
        }
        Object correctOption = correctAnswer.get("selectedOption");
        if (!(correctOption instanceof String correctText) || correctText.isBlank()) {
            throw invalidQuestion("缺少正确答案");
        }
        if (!optionTexts.contains(correctText)) {
            throw invalidQuestion("正确答案不在选项中");
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !(submitted.get("selectedOption") instanceof String selectedOption)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 selectedOption");
        }
        Object correctObject = question.getCorrectAnswer().get("selectedOption");
        if (!(correctObject instanceof String correctOption)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "缺少正确答案");
        }
        String selected = selectedOption.trim();
        String correct = correctOption.trim();
        Map<String, Object> details = new HashMap<>();
        details.put("selectedOption", selected);
        details.put("correctOption", correct);

        if (selected.isBlank()) {
            return new QuestionResult(false, BigDecimal.ZERO.setScale(4), "EMPTY_ANSWER", details);
        }
        if (selected.equalsIgnoreCase(correct)) {
            return new QuestionResult(true, BigDecimal.ONE.setScale(4), null, details);
        }
        return new QuestionResult(false, BigDecimal.ZERO.setScale(4), "WRONG_OPTION", details);
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
