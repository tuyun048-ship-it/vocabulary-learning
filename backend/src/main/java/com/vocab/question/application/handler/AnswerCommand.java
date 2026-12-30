package com.vocab.question.application.handler;

import java.util.Map;

public record AnswerCommand(Map<String, Object> answer) {
}
