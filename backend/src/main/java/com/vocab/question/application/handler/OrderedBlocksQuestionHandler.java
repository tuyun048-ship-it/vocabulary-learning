package com.vocab.question.application.handler;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 词块排序题：文字模式听力拼句和中译英词块排序。
 */
public class OrderedBlocksQuestionHandler implements QuestionHandler {

    private final QuestionType type;

    public OrderedBlocksQuestionHandler(QuestionType type) {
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
            throw invalidQuestion("排序题缺少题目内容或正确答案");
        }
        if (!(content.get("blocks") instanceof List<?> blocks) || blocks.size() < 2) {
            throw invalidQuestion("排序题至少需要两个词块");
        }
        if (!(correct.get("orderedBlocks") instanceof List<?> ordered) || ordered.isEmpty()) {
            throw invalidQuestion("排序题缺少正确顺序");
        }
        for (Object block : blocks) {
            if (!(block instanceof String text) || text.isBlank()) {
                throw invalidQuestion("词块必须是非空字符串");
            }
        }
        for (Object block : ordered) {
            if (!(block instanceof String text) || text.isBlank()) {
                throw invalidQuestion("正确顺序必须是非空字符串");
            }
        }
    }

    @Override
    public QuestionResult evaluate(Question question, AnswerCommand answer) {
        Map<String, Object> submitted = answer.answer();
        if (submitted == null || !(submitted.get("orderedBlocks") instanceof List<?> submittedBlocks)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_INVALID, "缺少 orderedBlocks");
        }
        if (!(question.getCorrectAnswer().get("orderedBlocks") instanceof List<?> correctBlocks)) {
            throw new BusinessException(ErrorCode.QUESTION_INVALID, "排序题缺少正确答案");
        }
        List<String> submittedTexts = new ArrayList<>();
        for (Object block : submittedBlocks) {
            submittedTexts.add(String.valueOf(block).trim());
        }
        List<String> correctTexts = new ArrayList<>();
        for (Object block : correctBlocks) {
            correctTexts.add(String.valueOf(block).trim());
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
        return new QuestionResult(false, completionRate, "WRONG_ORDER", details);
    }

    private static BusinessException invalidQuestion(String message) {
        return new BusinessException(ErrorCode.QUESTION_INVALID, message);
    }
}
