package com.vocab.question;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class QuestionApiIntegrationTest {

    private static final String APPLE_WORD_ID = "00000000-0000-4000-8000-000000000001";
    private static final String APPLE_MC_ID = "00000000-0000-4000-8000-000000004001";
    private static final String APPLE_FILL_ID = "00000000-0000-4000-8000-000000006001";
    private static final String BOOK_MC_ID = "00000000-0000-4000-8000-000000004002";
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-999999999999";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanLearningState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM question_attempt");
        jdbcTemplate.update("DELETE FROM learning_event");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM session_word");
        jdbcTemplate.update("DELETE FROM session_run");
        jdbcTemplate.update("DELETE FROM learning_session");
        jdbcTemplate.update("DELETE FROM user_word");
    }

    @Test
    void getsNextQuestionAndStartsItWithoutCorrectAnswer() throws Exception {
        SessionContext context = startFirstSession();

        HttpResponse<String> next = get("/api/v1/questions/next");
        assertEquals(200, next.statusCode(), next.body());
        assertEquals(APPLE_FILL_ID, extractDataId(next.body()));
        assertTrue(next.body().contains("\"questionType\":\"FILL_BLANK\""));
        assertTrue(next.body().contains("\"firstLetter\":\"a\""));
        assertTrue(next.body().contains("\"letterCount\":5"));
        assertFalse(next.body().contains("\"correctAnswer\""));

        HttpResponse<String> bySession = get(
                "/api/v1/questions/next?sessionId=" + context.sessionId()
        );
        assertEquals(200, bySession.statusCode(), bySession.body());
        assertEquals(APPLE_FILL_ID, extractDataId(bySession.body()));

        HttpResponse<String> detail = get("/api/v1/questions/" + APPLE_FILL_ID);
        assertEquals(200, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"wordId\":\"" + APPLE_WORD_ID + "\""));
        assertFalse(detail.body().contains("\"correctAnswer\""));

        HttpResponse<String> started = startQuestion(context, APPLE_FILL_ID);
        assertEquals(200, started.statusCode(), started.body());
        assertTrue(started.body().contains("\"attemptId\":\""));
        assertTrue(started.body().contains("\"status\":\"IN_PROGRESS\""));
        assertTrue(started.body().contains("\"questionId\":\"" + APPLE_FILL_ID + "\""));
        assertFalse(started.body().contains("\"correctAnswer\""));
    }

    @Test
    void submitsCorrectMultipleChoiceIdempotently() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());

        String body = submitBody(
                context,
                "{\"selectedOption\":\"apple\"}",
                "mc-correct-1"
        );
        HttpResponse<String> submitted = post(
                "/api/v1/questions/" + APPLE_MC_ID + "/submit",
                body
        );
        assertEquals(200, submitted.statusCode(), submitted.body());
        assertTrue(submitted.body().contains("\"isCorrect\":true"));
        assertTrue(submitted.body().contains("\"status\":\"SUBMITTED\""));
        assertTrue(submitted.body().contains("\"correctAnswer\":{\"selectedOption\":\"apple\"}"));
        assertTrue(submitted.body().contains("\"answerContent\":{\"selectedOption\":\"apple\"}"));
        assertTrue(submitted.body().contains("\"completionRate\":1.0"));
        assertTrue(submitted.body().contains("\"activeDurationMs\":"));
        String attemptId = extractDataId(submitted.body());

        HttpResponse<String> replay = post(
                "/api/v1/questions/" + APPLE_MC_ID + "/submit",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());
        assertEquals(attemptId, extractDataId(replay.body()));

        HttpResponse<String> attempts = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
        );
        assertEquals(200, attempts.statusCode(), attempts.body());
        assertTrue(attempts.body().contains("\"totalElements\":1"));

        HttpResponse<String> attemptDetail = get("/api/v1/attempts/" + attemptId);
        assertEquals(200, attemptDetail.statusCode(), attemptDetail.body());
        assertTrue(attemptDetail.body().contains("\"isCorrect\":true"));
        assertTrue(attemptDetail.body().contains("\"correctAnswer\":{\"selectedOption\":\"apple\"}"));
    }

    @Test
    void submitsWrongFillAndStopsWhenQuestionsExhausted() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startAndSubmit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "mc-for-fill"
        ).statusCode());

        HttpResponse<String> next = getNext(context);
        assertEquals(200, next.statusCode(), next.body());
        assertEquals(APPLE_FILL_ID, extractDataId(next.body()));
        assertTrue(next.body().contains("\"questionType\":\"FILL_BLANK\""));
        assertTrue(next.body().contains("\"letterCount\":5"));
        assertTrue(next.body().contains("\"firstLetter\":\"a\""));

        HttpResponse<String> fill = startAndSubmit(
                context,
                APPLE_FILL_ID,
                "{\"answer\":\"appl\"}",
                "fill-1"
        );
        assertEquals(200, fill.statusCode(), fill.body());
        assertTrue(fill.body().contains("\"isCorrect\":false"));
        assertTrue(fill.body().contains("\"errorType\":\"MISSING_LETTERS\""));
        assertTrue(fill.body().contains("\"completionRate\":0.8"));
        assertTrue(fill.body().contains("\"correctAnswer\":{\"answer\":\"apple\"}"));

        HttpResponse<String> exhausted = getNext(context);
        assertEquals(409, exhausted.statusCode(), exhausted.body());
        assertTrue(exhausted.body().contains("\"code\":\"QUESTION_NOT_AVAILABLE\""));
    }

    @Test
    void allowsTwoRetriesForFirstLearningAndMarksRetriesAsNonEvidence() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());

        HttpResponse<String> wrong = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"book\"}",
                "wrong-first"
        );
        assertEquals(200, wrong.statusCode(), wrong.body());
        assertTrue(wrong.body().contains("\"isCorrect\":false"));
        assertTrue(wrong.body().contains("\"evidenceEligible\":true"));
        assertTrue(wrong.body().contains("\"retryAvailable\":true"));
        String firstAttemptId = extractDataId(wrong.body());

        HttpResponse<String> retry = startQuestionRetry(context, APPLE_MC_ID);
        assertEquals(200, retry.statusCode(), retry.body());
        String retryAttemptId = extractAttemptId(retry.body());
        assertNotEquals(firstAttemptId, retryAttemptId);

        HttpResponse<String> retriedWrong = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"book\"}",
                "retry-wrong"
        );
        assertEquals(200, retriedWrong.statusCode(), retriedWrong.body());
        assertTrue(retriedWrong.body().contains("\"isCorrect\":false"));
        assertTrue(retriedWrong.body().contains("\"evidenceEligible\":false"));
        assertTrue(retriedWrong.body().contains("\"retryAvailable\":true"));

        HttpResponse<String> retry2 = startQuestionRetry(context, APPLE_MC_ID);
        assertEquals(200, retry2.statusCode(), retry2.body());

        HttpResponse<String> retriedCorrect = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "retry-correct"
        );
        assertEquals(200, retriedCorrect.statusCode(), retriedCorrect.body());
        assertTrue(retriedCorrect.body().contains("\"isCorrect\":true"));
        assertTrue(retriedCorrect.body().contains("\"evidenceEligible\":false"));

        HttpResponse<String> noMore = startQuestionRetry(context, APPLE_MC_ID);
        assertEquals(409, noMore.statusCode(), noMore.body());
        assertTrue(noMore.body().contains("\"code\":\"QUESTION_ALREADY_SUBMITTED\""));

        HttpResponse<String> attempts = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
                        + "&questionId=" + APPLE_MC_ID
        );
        assertEquals(200, attempts.statusCode(), attempts.body());
        assertTrue(attempts.body().contains("\"totalElements\":3"));
    }

    @Test
    void rejectsInvalidStateAndAnswerFormat() throws Exception {
        SessionContext context = startFirstSession();

        HttpResponse<String> beforeStart = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "early-submit"
        );
        assertEquals(409, beforeStart.statusCode(), beforeStart.body());
        assertTrue(beforeStart.body().contains("\"code\":\"QUESTION_NOT_AVAILABLE\""));

        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());

        HttpResponse<String> invalidAnswer = submit(
                context,
                APPLE_MC_ID,
                "{}",
                "invalid-answer"
        );
        assertEquals(422, invalidAnswer.statusCode(), invalidAnswer.body());
        assertTrue(invalidAnswer.body().contains("\"code\":\"QUESTION_ANSWER_INVALID\""));

        HttpResponse<String> correct = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "correct-after-invalid"
        );
        assertEquals(200, correct.statusCode(), correct.body());

        HttpResponse<String> anotherKey = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "another-key"
        );
        assertEquals(409, anotherKey.statusCode(), anotherKey.body());
        assertTrue(anotherKey.body().contains("\"code\":\"QUESTION_ALREADY_SUBMITTED\""));

        HttpResponse<String> startAgain = startQuestion(context, APPLE_MC_ID);
        assertEquals(409, startAgain.statusCode(), startAgain.body());
        assertTrue(startAgain.body().contains("\"code\":\"QUESTION_ALREADY_SUBMITTED\""));

        HttpResponse<String> wrongWord = startQuestion(context, BOOK_MC_ID);
        assertEquals(409, wrongWord.statusCode(), wrongWord.body());
        assertTrue(wrongWord.body().contains("\"code\":\"QUESTION_NOT_AVAILABLE\""));

        HttpResponse<String> unknown = get("/api/v1/questions/" + UNKNOWN_ID);
        assertEquals(404, unknown.statusCode(), unknown.body());
        assertTrue(unknown.body().contains("\"code\":\"QUESTION_NOT_FOUND\""));
    }

    @Test
    void listsAttemptHistoryWithFilters() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startAndSubmit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "history-mc"
        ).statusCode());
        assertEquals(200, startAndSubmit(
                context,
                APPLE_FILL_ID,
                "{\"answer\":\"apple\"}",
                "history-fill"
        ).statusCode());

        HttpResponse<String> all = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
        );
        assertEquals(200, all.statusCode(), all.body());
        assertTrue(all.body().contains("\"totalElements\":2"));

        HttpResponse<String> byWord = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
                        + "&wordId=" + APPLE_WORD_ID
        );
        assertEquals(200, byWord.statusCode(), byWord.body());
        assertTrue(byWord.body().contains("\"totalElements\":2"));

        HttpResponse<String> byQuestion = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
                        + "&questionId=" + APPLE_MC_ID
        );
        assertEquals(200, byQuestion.statusCode(), byQuestion.body());
        assertTrue(byQuestion.body().contains("\"totalElements\":1"));

        HttpResponse<String> byStatus = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
                        + "&status=SUBMITTED"
        );
        assertEquals(200, byStatus.statusCode(), byStatus.body());
        assertTrue(byStatus.body().contains("\"totalElements\":2"));

        HttpResponse<String> page = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
                        + "&size=1&page=0"
        );
        assertEquals(200, page.statusCode(), page.body());
        assertTrue(page.body().contains("\"size\":1"));
        assertTrue(page.body().contains("\"totalPages\":2"));
    }

    @Test
    void abandonsInProgressAttemptOnSessionExit() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());

        HttpResponse<String> exit = post(
                "/api/v1/learning/sessions/" + context.sessionId() + "/exit",
                "{\"idempotencyKey\":\"exit-question-1\"}"
        );
        assertEquals(200, exit.statusCode(), exit.body());

        HttpResponse<String> attempts = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
        );
        assertEquals(200, attempts.statusCode(), attempts.body());
        assertTrue(attempts.body().contains("\"status\":\"ABANDONED\""));
        assertTrue(attempts.body().contains("\"evidenceEligible\":false"));

        HttpResponse<String> lateSubmit = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "late-submit"
        );
        assertEquals(409, lateSubmit.statusCode(), lateSubmit.body());
        assertTrue(lateSubmit.body().contains("\"code\":\"LEARN_SESSION_INVALID_STATE\""));
    }

    @Test
    void recordsAnswerSubmittedEvent() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());
        HttpResponse<String> submitted = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "event-answer-1"
        );
        assertEquals(200, submitted.statusCode(), submitted.body());
        String attemptId = extractDataId(submitted.body());

        HttpResponse<String> events = get(
                "/api/v1/events?sessionId=" + context.sessionId()
                        + "&eventType=ANSWER_SUBMITTED"
        );
        assertEquals(200, events.statusCode(), events.body());
        assertTrue(events.body().contains("\"totalElements\":1"));
        assertTrue(events.body().contains("\"attemptId\":\"" + attemptId + "\""));
        assertTrue(events.body().contains("\"isCorrect\":true"));
        assertTrue(events.body().contains("\"questionType\":\"MULTIPLE_CHOICE\""));
        assertTrue(events.body().contains("\"targetAbility\":\"WORD_RECALL\""));
        assertTrue(events.body().contains("\"wordId\":\"" + APPLE_WORD_ID + "\""));
    }

    @Test
    void repeatedStartReturnsTheSameInProgressAttempt() throws Exception {
        SessionContext context = startFirstSession();

        HttpResponse<String> first = startQuestion(context, APPLE_MC_ID);
        HttpResponse<String> second = startQuestion(context, APPLE_MC_ID);

        assertEquals(200, first.statusCode(), first.body());
        assertEquals(200, second.statusCode(), second.body());
        assertEquals(extractAttemptId(first.body()), extractAttemptId(second.body()));
        assertTrue(second.body().contains("\"status\":\"IN_PROGRESS\""));
    }

    @Test
    void timeoutRestartRejectsOldRunAndCommitsRestart() throws Exception {
        SessionContext context = startFirstSession();
        assertEquals(200, startQuestion(context, APPLE_MC_ID).statusCode());

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update(
                "UPDATE learning_session SET last_active_at = DATE_SUB(UTC_TIMESTAMP(3), INTERVAL 6 MINUTE) WHERE id = ?",
                context.sessionId()
        );

        HttpResponse<String> submit = submit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "timeout-submit"
        );
        assertEquals(409, submit.statusCode(), submit.body());
        assertTrue(submit.body().contains("\"code\":\"LEARN_SESSION_RESTART_REQUIRED\""));

        HttpResponse<String> current = get("/api/v1/learning/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(current.body().contains("\"runNumber\":2"));
        assertTrue(current.body().contains("\"completedWords\":0"));

        HttpResponse<String> attempts = get(
                "/api/v1/attempts?sessionId=" + context.sessionId()
        );
        assertEquals(200, attempts.statusCode(), attempts.body());
        assertTrue(attempts.body().contains("\"status\":\"ABANDONED\""));
    }

    private HttpResponse<String> getNext(SessionContext context) throws Exception {
        return get("/api/v1/questions/next?sessionId=" + context.sessionId());
    }

    private SessionContext startFirstSession() throws Exception {
        HttpResponse<String> response = postEmpty("/api/v1/learning/first-session");
        assertEquals(200, response.statusCode(), response.body());
        return new SessionContext(
                extractDataId(response.body()),
                extractCurrentRunId(response.body())
        );
    }

    private HttpResponse<String> startQuestion(
            SessionContext context,
            String questionId
    ) throws Exception {
        String body = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId() + "\"}";
        return post("/api/v1/questions/" + questionId + "/start", body);
    }

    private HttpResponse<String> startQuestionRetry(
            SessionContext context,
            String questionId
    ) throws Exception {
        String body = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId()
                + "\",\"retry\":true}";
        return post("/api/v1/questions/" + questionId + "/start", body);
    }

    private HttpResponse<String> submit(
            SessionContext context,
            String questionId,
            String answerJson,
            String idempotencyKey
    ) throws Exception {
        return post(
                "/api/v1/questions/" + questionId + "/submit",
                submitBody(context, answerJson, idempotencyKey)
        );
    }

    private String submitBody(
            SessionContext context,
            String answerJson,
            String idempotencyKey
    ) {
        return "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId()
                + "\",\"answer\":" + answerJson
                + ",\"activeDurationMs\":1000"
                + ",\"idempotencyKey\":\"" + idempotencyKey + "\"}";
    }

    private HttpResponse<String> startAndSubmit(
            SessionContext context,
            String questionId,
            String answerJson,
            String idempotencyKey
    ) throws Exception {
        HttpResponse<String> started = startQuestion(context, questionId);
        assertEquals(200, started.statusCode(), started.body());
        return submit(context, questionId, answerJson, idempotencyKey);
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        ).GET().build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        )
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postEmpty(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        )
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String extractDataId(String body) {
        return extractByPattern(body, "\"data\":\\{\"id\":\"([^\"]+)\"", "data.id");
    }

    private static String extractCurrentRunId(String body) {
        return extractByPattern(body, "\"currentRun\":\\{\"id\":\"([^\"]+)\"", "currentRun.id");
    }

    private static String extractAttemptId(String body) {
        return extractByPattern(body, "\"data\":\\{\"attemptId\":\"([^\"]+)\"", "data.attemptId");
    }

    private static String extractByPattern(String body, String pattern, String fieldName) {
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        assertTrue(matcher.find(), fieldName + " not found in response: " + body);
        return matcher.group(1);
    }

    private record SessionContext(String sessionId, String sessionRunId) {
    }
}
