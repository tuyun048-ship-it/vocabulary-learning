package com.vocab.learning;

import org.junit.jupiter.api.AfterEach;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LearningDropAndRemedialIntegrationTest {

    private static final String USER_ID = "11111111-1111-4111-8111-111111111111";
    private static final String SIMILAR_GROUP_ID = "00000000-0000-4000-8000-00000000A001";
    private static final String MORNING_ID = "00000000-0000-4000-8000-000000000009";
    private static final String APPLE_ID = "00000000-0000-4000-8000-000000000001";
    private static final String APPLE_FILL_ID = "00000000-0000-4000-8000-000000006001";
    private static final String APPLE_MC_ID = "00000000-0000-4000-8000-000000004001";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    @AfterEach
    void cleanLearningState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM relation_drop");
        jdbcTemplate.update("DELETE FROM relation_buffer");
        jdbcTemplate.update("DELETE FROM question_attempt");
        jdbcTemplate.update("DELETE FROM learning_event");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM session_word");
        jdbcTemplate.update("DELETE FROM session_run");
        jdbcTemplate.update("DELETE FROM learning_session");
        jdbcTemplate.update("DELETE FROM user_word");
    }

    @Test
    void relationBufferDropsAtThreeAndCorrectAnswerRemovesTheWord() throws Exception {
        SessionContext context = startFirstSession();

        answerAndComplete("00000000-0000-4000-8000-000000000001",
                "00000000-0000-4000-8000-000000006001",
                "00000000-0000-4000-8000-000000004001",
                "apple", context);
        answerAndComplete("00000000-0000-4000-8000-000000000021",
                "00000000-0000-4000-8000-000000006021",
                "00000000-0000-4000-8000-000000004021",
                "afternoon", context);
        answerAndComplete("00000000-0000-4000-8000-000000000002",
                "00000000-0000-4000-8000-000000006002",
                "00000000-0000-4000-8000-000000004002",
                "book", context);
        answerAndComplete("00000000-0000-4000-8000-000000000010",
                "00000000-0000-4000-8000-000000006010",
                "00000000-0000-4000-8000-000000004010",
                "evening", context);
        answerAndComplete("00000000-0000-4000-8000-000000000006",
                "00000000-0000-4000-8000-000000006006",
                "00000000-0000-4000-8000-000000004006",
                "family", context);
        answerAndComplete("00000000-0000-4000-8000-000000000005",
                "00000000-0000-4000-8000-000000006005",
                "00000000-0000-4000-8000-000000004005",
                "friend", context);

        answerBase("00000000-0000-4000-8000-000000006009",
                "00000000-0000-4000-8000-000000004009",
                "morning", context);
        HttpResponse<String> drop = getNext(context);
        assertEquals(200, drop.statusCode(), drop.body());
        assertFalse(drop.body().contains("\"questionType\":\"FILL_BLANK\""));
        assertFalse(drop.body().contains("\"questionType\":\"MULTIPLE_CHOICE\""));
        assertEquals(3L, activeBufferCount());

        String dropQuestionId = extractDataId(drop.body());
        HttpResponse<String> dropStart = startQuestion(context, dropQuestionId, false);
        assertEquals(200, dropStart.statusCode(), dropStart.body());
        HttpResponse<String> wrong = submit(
                context,
                dropQuestionId,
                "{\"answers\":[\"come\",\"come\",\"learns\"]}",
                "drop-wrong"
        );
        assertEquals(200, wrong.statusCode(), wrong.body());
        assertTrue(wrong.body().contains("\"isCorrect\":false"));
        assertTrue(wrong.body().contains("\"retryAvailable\":true"));
        assertEquals(3L, activeBufferCount());

        HttpResponse<String> retryStart = startQuestion(context, dropQuestionId, true);
        assertEquals(200, retryStart.statusCode(), retryStart.body());
        HttpResponse<String> correct = submit(
                context,
                dropQuestionId,
                "{\"answers\":[\"came\",\"comes\",\"learn\"]}",
                "drop-correct"
        );
        assertEquals(200, correct.statusCode(), correct.body());
        assertTrue(correct.body().contains("\"isCorrect\":true"));
        assertEquals(2L, activeBufferCount());
        assertEquals("CORRECT", new JdbcTemplate(dataSource).queryForObject(
                "SELECT status FROM relation_drop WHERE user_id = ? AND target_word_id = ? "
                        + "ORDER BY created_at DESC LIMIT 1",
                String.class,
                USER_ID,
                MORNING_ID
        ));
    }

    @Test
    void unitEndingReopensWrongWordsAndLoopsUntilCorrect() throws Exception {
        SessionContext context = startFirstSession();
        startQuestion(context, APPLE_FILL_ID, false);
        submit(context, APPLE_FILL_ID, "{\"answer\":\"appl\"}", "remedial-wrong");
        startQuestion(context, APPLE_MC_ID, false);
        submit(context, APPLE_MC_ID, "{\"selectedOption\":\"apple\"}", "remedial-mc");
        completeWord(context, APPLE_ID);

        for (String wordId : new String[]{
                "00000000-0000-4000-8000-000000000021",
                "00000000-0000-4000-8000-000000000002",
                "00000000-0000-4000-8000-000000000010",
                "00000000-0000-4000-8000-000000000006",
                "00000000-0000-4000-8000-000000000005",
                "00000000-0000-4000-8000-000000000009",
                "00000000-0000-4000-8000-000000000004",
                "00000000-0000-4000-8000-000000000008",
                "00000000-0000-4000-8000-000000000007"
        }) {
            completeWord(context, wordId);
        }

        HttpResponse<String> remedial = postEmpty(
                "/api/v1/learning/sessions/" + context.sessionId() + "/remedial"
        );
        assertEquals(200, remedial.statusCode(), remedial.body());
        assertTrue(remedial.body().contains("\"phase\":\"REMEDIAL\""));
        assertTrue(remedial.body().contains("\"completedWords\":9"));
        assertTrue(remedial.body().contains("\"currentSequenceNo\":1"));

        HttpResponse<String> next = getNext(context);
        assertEquals(200, next.statusCode(), next.body());
        assertEquals(APPLE_FILL_ID, extractDataId(next.body()));
        HttpResponse<String> retry = startQuestion(context, APPLE_FILL_ID, false);
        assertEquals(200, retry.statusCode(), retry.body());
        HttpResponse<String> corrected = submit(
                context,
                APPLE_FILL_ID,
                "{\"answer\":\"apple\"}",
                "remedial-correct"
        );
        assertEquals(200, corrected.statusCode(), corrected.body());
        assertTrue(corrected.body().contains("\"isCorrect\":true"));

        HttpResponse<String> noMoreWrong = getNext(context);
        assertEquals(409, noMoreWrong.statusCode(), noMoreWrong.body());
        completeWord(context, APPLE_ID);
        HttpResponse<String> detail = get(
                "/api/v1/learning/sessions/" + context.sessionId()
        );
        assertEquals(200, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"phase\":\"REMEDIAL\""));
        assertTrue(detail.body().contains("\"completedWords\":10"));
    }

    private void answerAndComplete(
            String wordId,
            String fillId,
            String mcId,
            String spelling,
            SessionContext context
    ) throws Exception {
        answerBase(fillId, mcId, spelling, context);
        HttpResponse<String> next = getNext(context);
        assertEquals(409, next.statusCode(), next.body());
        completeWord(context, wordId);
    }

    private void answerBase(
            String fillId,
            String mcId,
            String spelling,
            SessionContext context
    ) throws Exception {
        HttpResponse<String> fill = startQuestion(context, fillId, false);
        assertEquals(200, fill.statusCode(), fill.body());
        HttpResponse<String> fillSubmit = submit(
                context,
                fillId,
                "{\"answer\":\"" + spelling + "\"}",
                fillId + "-answer"
        );
        assertEquals(200, fillSubmit.statusCode(), fillSubmit.body());
        HttpResponse<String> mc = startQuestion(context, mcId, false);
        assertEquals(200, mc.statusCode(), mc.body());
        HttpResponse<String> mcSubmit = submit(
                context,
                mcId,
                "{\"selectedOption\":\"" + spelling + "\"}",
                mcId + "-answer"
        );
        assertEquals(200, mcSubmit.statusCode(), mcSubmit.body());
    }

    private void completeWord(SessionContext context, String wordId) throws Exception {
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + context.sessionId() + "/complete-word",
                "{\"wordId\":\"" + wordId + "\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());
    }

    private long activeBufferCount() {
        return new JdbcTemplate(dataSource).queryForObject(
                "SELECT COUNT(*) FROM relation_buffer "
                        + "WHERE user_id = ? AND group_id = ? AND active = TRUE",
                Long.class,
                USER_ID,
                SIMILAR_GROUP_ID
        );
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
            String questionId,
            boolean retry
    ) throws Exception {
        String body = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId()
                + "\"" + (retry ? ",\"retry\":true" : "") + "}";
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
                "{\"sessionId\":\"" + context.sessionId()
                        + "\",\"sessionRunId\":\"" + context.sessionRunId()
                        + "\",\"answer\":" + answerJson
                        + ",\"activeDurationMs\":1000"
                        + ",\"idempotencyKey\":\"" + idempotencyKey + "\"}"
        );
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

    private static String extractByPattern(String body, String pattern, String name) {
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        assertTrue(matcher.find(), "missing " + name + " in " + body);
        return matcher.group(1);
    }

    private record SessionContext(String sessionId, String sessionRunId) {
    }
}
