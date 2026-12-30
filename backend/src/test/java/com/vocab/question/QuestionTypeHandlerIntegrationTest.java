package com.vocab.question;

import com.vocab.question.application.handler.AnswerCommand;
import com.vocab.question.application.handler.QuestionHandler;
import com.vocab.question.application.handler.QuestionResult;
import com.vocab.question.domain.Question;
import com.vocab.question.domain.QuestionType;
import com.vocab.question.infrastructure.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class QuestionTypeHandlerIntegrationTest {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private List<QuestionHandler> handlers;

    @Test
    void allTwelveQuestionTypesValidateAndGradeCorrectAndWrongAnswers() {
        List<Case> cases = List.of(
                new Case(QuestionType.MULTIPLE_CHOICE, "00000000-0000-4000-8000-000000004001",
                        Map.of("selectedOption", "apple"), Map.of("selectedOption", "book")),
                new Case(QuestionType.FILL_BLANK, "00000000-0000-4000-8000-000000006001",
                        Map.of("answer", "apple"), Map.of("answer", "appl")),
                new Case(QuestionType.WORD_MATCHING, "00000000-0000-4000-8000-000000007008",
                        Map.of("matches", Map.of("交谈", "talk", "说", "say", "听", "listen")),
                        Map.of("matches", Map.of("交谈", "listen", "说", "say", "听", "listen"))),
                new Case(QuestionType.WORD_MATCHING_LISTENING,
                        "00000000-0000-4000-8000-000000007009",
                        Map.of("matches", Map.of("说", "say", "交谈", "talk", "听", "listen")),
                        Map.of("matches", Map.of("说", "talk", "交谈", "say", "听", "listen"))),
                new Case(QuestionType.MEANING_CHOICE, "00000000-0000-4000-8000-000000007010",
                        Map.of("selectedOption", "回答；答案"), Map.of("selectedOption", "问题")),
                new Case(QuestionType.CONTEXT_FILL, "00000000-0000-4000-8000-000000007003",
                        Map.of("selectedOption", "afternoon"), Map.of("selectedOption", "morning")),
                new Case(QuestionType.GRAMMAR, "00000000-0000-4000-8000-000000007001",
                        Map.of("answers", List.of("came", "comes", "learn")),
                        Map.of("answers", List.of("come", "come", "learns"))),
                new Case(QuestionType.DIALOGUE_COMPLETION, "00000000-0000-4000-8000-000000007002",
                        Map.of("selectedOption", "We'll be in New York in forty minutes."),
                        Map.of("selectedOption", "I like apples.")),
                new Case(QuestionType.SENTENCE_TRANSLATION, "00000000-0000-4000-8000-000000007004",
                        Map.of("selectedOption", "我们的老师非常和蔼。"),
                        Map.of("selectedOption", "我们的学校离家很近。")),
                new Case(QuestionType.WORD_BLOCK_ORDERING, "00000000-0000-4000-8000-000000007005",
                        Map.of("orderedBlocks", List.of("我", "每天", "教", "英语。")),
                        Map.of("orderedBlocks", List.of("每天", "我", "教", "英语。"))),
                new Case(QuestionType.LISTENING, "00000000-0000-4000-8000-000000007007",
                        Map.of("orderedBlocks", List.of("Please", "speak", "slowly.")),
                        Map.of("orderedBlocks", List.of("speak", "Please", "slowly."))),
                new Case(QuestionType.SENTENCE_INPUT, "00000000-0000-4000-8000-000000007006",
                        Map.of("answer", "Teaching is a difficult job."),
                        Map.of("answer", "Teaching is an easy job."))
        );

        for (Case testCase : cases) {
            Question question = questionRepository.findById(testCase.questionId()).orElseThrow();
            QuestionHandler handler = handlers.stream()
                    .filter(candidate -> candidate.getType() == testCase.type())
                    .findFirst()
                    .orElseThrow();
            handler.validate(question);
            QuestionResult correct = handler.evaluate(question, new AnswerCommand(testCase.correct()));
            QuestionResult wrong = handler.evaluate(question, new AnswerCommand(testCase.wrong()));
            assertTrue(correct.correct(), testCase.type() + " should accept the seeded correct answer");
            assertFalse(wrong.correct(), testCase.type() + " should reject the seeded wrong answer");
        }
    }

    private record Case(
            QuestionType type,
            String questionId,
            Map<String, Object> correct,
            Map<String, Object> wrong
    ) {
    }
}
