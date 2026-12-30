package com.vocab.question.application.handler;

import com.vocab.question.domain.QuestionType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuestionHandlerConfig {

    @Bean
    public QuestionHandler wordMatchingHandler() {
        return new MatchingQuestionHandler(QuestionType.WORD_MATCHING);
    }

    @Bean
    public QuestionHandler wordMatchingListeningHandler() {
        return new MatchingQuestionHandler(QuestionType.WORD_MATCHING_LISTENING);
    }

    @Bean
    public QuestionHandler meaningChoiceHandler() {
        return new ChoiceQuestionHandler(QuestionType.MEANING_CHOICE);
    }

    @Bean
    public QuestionHandler fillBlankHandler() {
        return new TextAnswerQuestionHandler(QuestionType.FILL_BLANK);
    }

    @Bean
    public QuestionHandler contextFillHandler() {
        return new ChoiceQuestionHandler(QuestionType.CONTEXT_FILL);
    }

    @Bean
    public QuestionHandler dialogueCompletionHandler() {
        return new ChoiceQuestionHandler(QuestionType.DIALOGUE_COMPLETION);
    }

    @Bean
    public QuestionHandler sentenceTranslationHandler() {
        return new ChoiceQuestionHandler(QuestionType.SENTENCE_TRANSLATION);
    }

    @Bean
    public QuestionHandler wordBlockOrderingHandler() {
        return new OrderedBlocksQuestionHandler(QuestionType.WORD_BLOCK_ORDERING);
    }

    @Bean
    public QuestionHandler listeningHandler() {
        return new OrderedBlocksQuestionHandler(QuestionType.LISTENING);
    }

    @Bean
    public QuestionHandler sentenceInputHandler() {
        return new TextAnswerQuestionHandler(QuestionType.SENTENCE_INPUT);
    }
}
