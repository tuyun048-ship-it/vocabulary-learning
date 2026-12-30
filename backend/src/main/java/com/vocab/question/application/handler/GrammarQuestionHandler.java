package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GrammarQuestionHandler implements QuestionHandler {

    @Override
    public QuestionType getType() {
        return QuestionType.GRAMMAR;
    }

    @Override
    public void validate(Question question) {
        Map<String, Object> content = question.getQuestionContent();
        Map<String, Object> correct = question.getCorrectAnswer();
        if (content == null || correct == null) {
            throw invalidQuestion("语法题缺少题目内容或正确答案");
        }
        if (!(content.get("blanks") instanceof List<?> blanks) || blanks.isEmpty()) {
            throw invalidQuestion("语法题缺少空格");
        }
        if (!(correct.get("answers") instanceof List<?> answers) || answers.size() != blanks.size()) {
            throw invalidQuestion("语法题正确答案数量不匹配");
        }
        for (Object blank : blanks) {
            if (!(blank instanceof Map<?, ?> blankMap)
                    || !(blankMap.get("sentence") instanceof String sentence)
                    || sentence.isBlank()
                    || !(blankMap.get("options") instanceof List<?> options)
                    || options.size() < 2) {
                throw invalidQuestion("语法题每个空格需要 sentence 和至少两个 options");
            }
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !(submitted.get("answers") instanceof List<?> submittedAnswers)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 answers");
        }
        if (!(question.getCorrectAnswer().get("answers") instanceof List<?> correctAnswers)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "语法题缺少正确答案");
        }
        List<String> submittedTexts = new ArrayList<>();
        for (Object value : submittedAnswers) {
            submittedTexts.add(String.valueOf(value).trim());
        }
        List<String> correctTexts = new ArrayList<>();
        for (Object value : correctAnswers) {
            correctTexts.add(String.valueOf(value).trim());
        }
        int matched = 0;
        for (int i = 0; i < Math.min(submittedTexts.size(), correctTexts.size()); i++) {
            if (submittedTexts.get(i).equalsIgnoreCase(correctTexts.get(i))) {
                matched++;
            }
        }
        BigDecimal completionRate = correctTexts.isEmpty()
                ? BigDecimal.ONE.setScale(4)
                : BigDecimal.valueOf(matched)
                .divide(BigDecimal.valueOf(correctTexts.size()), 4, RoundingMode.HALF_UP);
        Map<String, Object> details = new HashMap<>();
        details.put("matched", matched);
        details.put("total", correctTexts.size());
        if (matched == correctTexts.size() && submittedTexts.size() == correctTexts.size()) {
            return new QuestionResult(true, BigDecimal.ONE.setScale(4), null, details);
        }
        return new QuestionResult(false, completionRate, "WRONG_GRAMMAR", details);
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
