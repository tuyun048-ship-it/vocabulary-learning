package com.vocab.learning;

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
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LearningSessionApiIntegrationTest {

    private static final String APPLE_ID = "00000000-0000-4000-8000-000000000001";
    private static final String BOOK_ID = "00000000-0000-4000-8000-000000000002";
    private static final String AFTERNOON_ID = "00000000-0000-4000-8000-000000000021";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanLearningState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM review_task");
        jdbcTemplate.update("DELETE FROM review_plan");
        jdbcTemplate.update("DELETE FROM question_attempt");
        jdbcTemplate.update("DELETE FROM learning_event");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM session_word");
        jdbcTemplate.update("DELETE FROM session_run");
        jdbcTemplate.update("DELETE FROM learning_session");
        jdbcTemplate.update("DELETE FROM user_word");
    }

    @Test
    void startsFirstSessionAndReturnsCurrentWord() throws Exception {
        HttpResponse<String> start = postEmpty("/api/v1/learning/first-session");

        assertEquals(200, start.statusCode(), start.body());
        assertTrue(start.body().contains("\"code\":\"00000\""));
        assertTrue(start.body().contains("\"sessionType\":\"FIRST_LEARNING\""));
        assertTrue(start.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(start.body().contains("\"totalWords\":10"));
        assertTrue(
                Pattern.compile("\"startedAt\":\"[^\"]+Z\"").matcher(start.body()).find(),
                "startedAt should be a UTC ISO-8601 instant"
        );
        String sessionId = extractDataId(start.body());

        HttpResponse<String> current = get("/api/v1/learning/current");
        assertEquals(200, current.statusCode(), current.body());
        assertEquals(sessionId, extractDataId(current.body()));
        assertTrue(current.body().contains("\"spelling\":\"apple\""));

        HttpResponse<String> currentWord = get(
                "/api/v1/learning/sessions/" + sessionId + "/current-word"
        );
        assertEquals(200, currentWord.statusCode(), currentWord.body());
        assertTrue(currentWord.body().contains("\"status\":\"IN_PROGRESS\""));
        assertEquals(APPLE_ID, extractCurrentWordId(currentWord.body()));
    }

    @Test
    void completesCurrentWordAndAdvancesProgress() throws Exception {
        String sessionId = startFirstSession();

        HttpResponse<String> currentWord = get(
                "/api/v1/learning/sessions/" + sessionId + "/current-word"
        );
        assertEquals(200, currentWord.statusCode(), currentWord.body());
        String wordId = extractCurrentWordId(currentWord.body());

        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete-word",
                "{\"wordId\":\"" + wordId + "\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());
        assertTrue(completed.body().contains("\"completedWords\":1"));
        assertTrue(completed.body().contains("\"progressPercent\":10.0"));
        assertTrue(completed.body().contains("\"currentSequenceNo\":2"));

        HttpResponse<String> progress = get(
                "/api/v1/learning/sessions/" + sessionId + "/progress"
        );
        assertEquals(200, progress.statusCode(), progress.body());
        assertTrue(progress.body().contains("\"completedWords\":1"));

        HttpResponse<String> nextWord = get(
                "/api/v1/learning/sessions/" + sessionId + "/current-word"
        );
        assertEquals(200, nextWord.statusCode(), nextWord.body());
        assertEquals(AFTERNOON_ID, extractCurrentWordId(nextWord.body()));
        assertTrue(nextWord.body().contains("\"spelling\":\"afternoon\""));
    }

    @Test
    void rejectsWrongWordAndUnknownSession() throws Exception {
        String sessionId = startFirstSession();

        HttpResponse<String> wrongWord = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete-word",
                "{\"wordId\":\"" + BOOK_ID + "\"}"
        );
        assertEquals(422, wrongWord.statusCode(), wrongWord.body());
        assertTrue(wrongWord.body().contains("\"code\":\"LEARN_WORD_NOT_CURRENT\""));

        HttpResponse<String> unknownSession = get(
                "/api/v1/learning/sessions/00000000-0000-4000-8000-999999999999"
        );
        assertEquals(404, unknownSession.statusCode(), unknownSession.body());
        assertTrue(unknownSession.body().contains("\"code\":\"LEARN_SESSION_NOT_FOUND\""));
    }

    @Test
    void completesSessionOnlyAfterAllWordsAndReplaysIdempotently() throws Exception {
        String sessionId = startFirstSession();

        HttpResponse<String> tooEarly = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete",
                "{\"idempotencyKey\":\"complete-early\"}"
        );
        assertEquals(422, tooEarly.statusCode(), tooEarly.body());
        assertTrue(tooEarly.body().contains("\"code\":\"LEARN_WORD_NOT_COMPLETED\""));

        completeAllWords(sessionId);

        String body = "{\"idempotencyKey\":\"complete-1\"}";
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete",
                body
        );
        assertEquals(200, completed.statusCode(), completed.body());
        assertTrue(completed.body().contains("\"status\":\"COMPLETED\""));
        assertTrue(completed.body().contains("\"completedWords\":10"));
        assertTrue(completed.body().contains("\"progressPercent\":100.0"));

        HttpResponse<String> replay = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());
        assertTrue(replay.body().contains("\"status\":\"COMPLETED\""));
    }

    @Test
    void restartsSessionWithNewRunAndReplaysIdempotently() throws Exception {
        String sessionId = startFirstSession();
        completeFirstWord(sessionId);

        String body = "{\"idempotencyKey\":\"restart-1\",\"reason\":\"test\"}";
        HttpResponse<String> restarted = post(
                "/api/v1/learning/sessions/" + sessionId + "/restart",
                body
        );
        assertEquals(200, restarted.statusCode(), restarted.body());
        assertTrue(restarted.body().contains("\"runNumber\":2"));
        assertTrue(restarted.body().contains("\"completedWords\":0"));
        String runId = extractCurrentRunId(restarted.body());

        HttpResponse<String> replay = post(
                "/api/v1/learning/sessions/" + sessionId + "/restart",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());
        assertTrue(replay.body().contains("\"runNumber\":2"));
        assertEquals(runId, extractCurrentRunId(replay.body()));
    }

    @Test
    void exitsSessionAndKeepsItResumable() throws Exception {
        String sessionId = startFirstSession();
        String body = "{\"idempotencyKey\":\"exit-1\"}";

        HttpResponse<String> exited = post(
                "/api/v1/learning/sessions/" + sessionId + "/exit",
                body
        );
        assertEquals(200, exited.statusCode(), exited.body());
        assertTrue(exited.body().contains("\"status\":\"EXITED\""));
        assertTrue(exited.body().contains("\"status\":\"ACTIVE\""));

        HttpResponse<String> replay = post(
                "/api/v1/learning/sessions/" + sessionId + "/exit",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());
        assertTrue(replay.body().contains("\"status\":\"EXITED\""));

        HttpResponse<String> current = get("/api/v1/learning/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"status\":\"EXITED\""));

        HttpResponse<String> resumed = postEmpty(
                "/api/v1/learning/sessions/" + sessionId + "/resume"
        );
        assertEquals(200, resumed.statusCode(), resumed.body());
        assertTrue(resumed.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(resumed.body().contains("\"runNumber\":1"));
    }

    @Test
    void restartsAfterFiveMinutesOfInactivity() throws Exception {
        String sessionId = startFirstSession();
        completeFirstWord(sessionId);

        HttpResponse<String> before = get("/api/v1/learning/sessions/" + sessionId);
        assertEquals(200, before.statusCode(), before.body());
        assertTrue(before.body().contains("\"completedWords\":1"));
        assertTrue(before.body().contains("\"runNumber\":1"));

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update(
                "UPDATE learning_session SET last_active_at = DATE_SUB(UTC_TIMESTAMP(3), INTERVAL 6 MINUTE) WHERE id = ?",
                sessionId
        );

        HttpResponse<String> current = get("/api/v1/learning/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(current.body().contains("\"runNumber\":2"));
        assertTrue(current.body().contains("\"completedWords\":0"));

        HttpResponse<String> events = get(
                "/api/v1/events?sessionId=" + sessionId + "&eventType=SESSION_RESTART"
        );
        assertEquals(200, events.statusCode(), events.body());
        assertTrue(events.body().contains("\"totalElements\":1"));
        assertTrue(events.body().contains("\"reason\":\"INACTIVITY_TIMEOUT\""));

        Integer interruptedRuns = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM session_run WHERE session_id = ? AND status = 'INTERRUPTED'",
                Integer.class,
                sessionId
        );
        assertEquals(1, interruptedRuns);
    }

    @Test
    void pausesAndResumesSessionPreservingProgress() throws Exception {
        String sessionId = startFirstSession();
        completeFirstWord(sessionId);

        HttpResponse<String> paused = postEmpty(
                "/api/v1/learning/sessions/" + sessionId + "/pause"
        );
        assertEquals(200, paused.statusCode(), paused.body());
        assertTrue(paused.body().contains("\"status\":\"PAUSED\""));
        assertTrue(paused.body().contains("\"completedWords\":1"));

        HttpResponse<String> current = get("/api/v1/learning/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"status\":\"PAUSED\""));

        HttpResponse<String> resumed = postEmpty(
                "/api/v1/learning/sessions/" + sessionId + "/resume"
        );
        assertEquals(200, resumed.statusCode(), resumed.body());
        assertTrue(resumed.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(resumed.body().contains("\"completedWords\":1"));
        assertTrue(resumed.body().contains("\"runNumber\":1"));
    }

    @Test
    void startsReviewSessionFromLearnedWords() throws Exception {
        String firstSessionId = startFirstSession();
        completeAllWords(firstSessionId);
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + firstSessionId + "/complete",
                "{\"idempotencyKey\":\"complete-review\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());

        HttpResponse<String> review = postEmpty("/api/v1/learning/review-session");

        assertEquals(200, review.statusCode(), review.body());
        assertTrue(review.body().contains("\"sessionType\":\"REVIEW\""));
        assertTrue(review.body().contains("\"totalWords\":10"));
        String reviewSessionId = extractDataId(review.body());

        HttpResponse<String> detail = get("/api/v1/learning/sessions/" + reviewSessionId);
        assertEquals(200, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"spelling\":\"apple\""));
        assertTrue(detail.body().contains("\"spelling\":\"book\""));
    }

    private String startFirstSession() throws Exception {
        HttpResponse<String> response = postEmpty("/api/v1/learning/first-session");
        assertEquals(200, response.statusCode(), response.body());
        return extractDataId(response.body());
    }

    private void completeFirstWord(String sessionId) throws Exception {
        HttpResponse<String> detail = get("/api/v1/learning/sessions/" + sessionId);
        String wordId = extractSessionWordIds(detail.body()).get(0);
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete-word",
                "{\"wordId\":\"" + wordId + "\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());
    }

    private void completeAllWords(String sessionId) throws Exception {
        HttpResponse<String> detail = get("/api/v1/learning/sessions/" + sessionId);
        assertEquals(200, detail.statusCode(), detail.body());
        List<String> wordIds = extractSessionWordIds(detail.body());
        assertEquals(10, wordIds.size());

        for (String wordId : wordIds) {
            HttpResponse<String> completed = post(
                    "/api/v1/learning/sessions/" + sessionId + "/complete-word",
                    "{\"wordId\":\"" + wordId + "\"}"
            );
            assertEquals(200, completed.statusCode(), completed.body());
        }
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

    private static String extractCurrentWordId(String body) {
        return extractByPattern(body, "\"word\":\\{\"id\":\"([^\"]+)\"", "word.id");
    }

    private static String extractCurrentRunId(String body) {
        return extractByPattern(body, "\"currentRun\":\\{\"id\":\"([^\"]+)\"", "currentRun.id");
    }

    private static List<String> extractSessionWordIds(String body) {
        Matcher matcher = Pattern.compile("\"word\":\\{\"id\":\"([^\"]+)\"")
                .matcher(body);
        List<String> ids = new ArrayList<>();
        while (matcher.find()) {
            ids.add(matcher.group(1));
        }
        return ids;
    }

    private static String extractByPattern(String body, String pattern, String fieldName) {
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        assertTrue(matcher.find(), fieldName + " not found in response: " + body);
        return matcher.group(1);
    }
}
