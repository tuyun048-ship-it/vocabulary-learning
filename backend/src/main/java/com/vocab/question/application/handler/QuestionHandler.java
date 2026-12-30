package com.vocab.question.application.handler;

import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;

public interface QuestionHandler {

    QuestionType getType();

    void validate(Question question);

    QuestionResult evaluate(Question question, AnswerCommand answer);
}
