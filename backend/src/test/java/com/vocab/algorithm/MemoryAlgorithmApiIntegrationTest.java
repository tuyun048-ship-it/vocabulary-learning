package com.vocab.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MemoryAlgorithmApiIntegrationTest {

    private static final String LOCAL_USER_ID = "11111111-1111-4111-8111-111111111111";
    private static final String APPLE_WORD_ID = "00000000-0000-4000-8000-000000000001";
    private static final String APPLE_MC_ID = "00000000-0000-4000-8000-000000004001";
    private static final String ADAPTIVE_ID = "00000000-0000-4000-8000-000000009001";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanMemoryState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM review_task");
        jdbcTemplate.update("DELETE FROM review_plan");
        jdbcTemplate.update("DELETE FROM algorithm_result");
        jdbcTemplate.update("DELETE FROM memory_state");
        jdbcTemplate.update("DELETE FROM question_attempt");
        jdbcTemplate.update("DELETE FROM learning_event");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM session_word");
        jdbcTemplate.update("DELETE FROM session_run");
        jdbcTemplate.update("DELETE FROM learning_session");
        jdbcTemplate.update("DELETE FROM user_word");
        jdbcTemplate.update("UPDATE algorithm_version SET status = 'INACTIVE'");
        jdbcTemplate.update(
                "UPDATE algorithm_version SET status = 'ACTIVE' WHERE id = ?",
                ADAPTIVE_ID
        );
    }

    @Test
    void completesSessionAndAutomaticallyCalculatesAdaptiveMemory() throws Exception {
        HttpResponse<String> current = get("/api/v1/algorithms/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"algorithmName\":\"adaptive\""));

        SessionContext session = startFirstSession();
        HttpResponse<String> submit = startAndSubmit(
                session,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "adaptive-correct-answer"
        );
        assertEquals(200, submit.statusCode(), submit.body());
        completeAllWords(session.sessionId());
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + session.sessionId() + "/complete",
                "{\"idempotencyKey\":\"adaptive-correct-complete\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());

        String appleUserWordId = appleUserWordId();
        HttpResponse<String> results = get(
                "/api/v1/algorithms/results?algorithmVersionId=" + ADAPTIVE_ID
                        + "&userWordId=" + appleUserWordId
                        + "&abilityType=WORD_RECALL"
        );
        assertEquals(200, results.statusCode(), results.body());
        assertTrue(results.body().contains("\"totalElements\":1"));
        assertTrue(results.body().contains("\"algorithmName\":\"adaptive\""));
        assertTrue(results.body().contains("\"current\":true"));
        assertTrue(results.body().contains("\"eligibleAttemptCount\":1"));
        assertTrue(results.body().contains("\"correctAttemptCount\":1"));

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT predicted_retention, half_life, confidence FROM algorithm_result "
                        + "WHERE user_word_id = ? AND algorithm_version_id = ? "
                        + "AND ability_type = 'WORD_RECALL'",
                appleUserWordId,
                ADAPTIVE_ID
        );
        assertTrue(((BigDecimal) row.get("half_life"))
                .compareTo(new BigDecimal("0.75")) > 0);
        assertTrue(((BigDecimal) row.get("confidence"))
                .compareTo(new BigDecimal("0.2")) > 0);
        assertTrue(((BigDecimal) row.get("predicted_retention"))
                .compareTo(BigDecimal.ZERO) > 0);

        Integer resultCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM algorithm_result WHERE algorithm_version_id = ?",
                Integer.class,
                ADAPTIVE_ID
        );
        assertEquals(70, resultCount);
        Integer memoryStateCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM memory_state WHERE algorithm_version_id = ?",
                Integer.class,
                ADAPTIVE_ID
        );
        assertEquals(70, memoryStateCount);
    }

    @Test
    void updatesAdaptiveMemoryAfterReviewAttempt() throws Exception {
        SessionContext firstSession = startFirstSession();
        HttpResponse<String> firstSubmit = startAndSubmit(
                firstSession,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "adaptive-update-first-answer"
        );
        assertEquals(200, firstSubmit.statusCode(), firstSubmit.body());
        completeAllWords(firstSession.sessionId());
        HttpResponse<String> firstCompleted = post(
                "/api/v1/learning/sessions/" + firstSession.sessionId() + "/complete",
                "{\"idempotencyKey\":\"adaptive-update-first-complete\"}"
        );
        assertEquals(200, firstCompleted.statusCode(), firstCompleted.body());

        String appleUserWordId = appleUserWordId();
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Map<String, Object> firstRow = jdbcTemplate.queryForMap(
                "SELECT half_life, confidence FROM algorithm_result "
                        + "WHERE user_word_id = ? AND algorithm_version_id = ? "
                        + "AND ability_type = 'WORD_RECALL' "
                        + "AND result_data->>'$.eligibleAttemptCount' = '1'",
                appleUserWordId,
                ADAPTIVE_ID
        );
        BigDecimal firstHalfLife = (BigDecimal) firstRow.get("half_life");
        BigDecimal firstConfidence = (BigDecimal) firstRow.get("confidence");
        BigDecimal firstPriority = jdbcTemplate.queryForObject(
                "SELECT CAST(result_data->>'$.reviewPriority' AS DECIMAL(8,6)) "
                        + "FROM algorithm_result WHERE user_word_id = ? "
                        + "AND algorithm_version_id = ? AND ability_type = 'WORD_RECALL' "
                        + "AND result_data->>'$.eligibleAttemptCount' = '1'",
                BigDecimal.class,
                appleUserWordId,
                ADAPTIVE_ID
        );

        HttpResponse<String> reviewResponse = postEmpty("/api/v1/learning/review-session");
        assertEquals(200, reviewResponse.statusCode(), reviewResponse.body());
        SessionContext reviewSession = new SessionContext(
                extractDataId(reviewResponse.body()),
                extractCurrentRunId(reviewResponse.body())
        );
        HttpResponse<String> currentWord = get(
                "/api/v1/learning/sessions/" + reviewSession.sessionId() + "/current-word"
        );
        assertEquals(200, currentWord.statusCode(), currentWord.body());
        assertTrue(currentWord.body().contains("\"spelling\":\"apple\""));

        HttpResponse<String> reviewSubmit = startAndSubmit(
                reviewSession,
                APPLE_MC_ID,
                "{\"selectedOption\":\"book\"}",
                "adaptive-update-review-answer"
        );
        assertEquals(200, reviewSubmit.statusCode(), reviewSubmit.body());
        completeAllWords(reviewSession.sessionId());
        HttpResponse<String> reviewCompleted = post(
                "/api/v1/learning/sessions/" + reviewSession.sessionId() + "/complete",
                "{\"idempotencyKey\":\"adaptive-update-review-complete\"}"
        );
        assertEquals(200, reviewCompleted.statusCode(), reviewCompleted.body());

        HttpResponse<String> results = get(
                "/api/v1/algorithms/results?algorithmVersionId=" + ADAPTIVE_ID
                        + "&userWordId=" + appleUserWordId
                        + "&abilityType=WORD_RECALL"
        );
        assertEquals(200, results.statusCode(), results.body());
        assertTrue(results.body().contains("\"totalElements\":2"));
        assertTrue(results.body().contains("\"eligibleAttemptCount\":2"));
        assertTrue(results.body().contains("\"correctAttemptCount\":1"));

        Map<String, Object> latestRow = jdbcTemplate.queryForMap(
                "SELECT half_life, confidence FROM algorithm_result "
                        + "WHERE user_word_id = ? AND algorithm_version_id = ? "
                        + "AND ability_type = 'WORD_RECALL' "
                        + "AND result_data->>'$.eligibleAttemptCount' = '2'",
                appleUserWordId,
                ADAPTIVE_ID
        );
        BigDecimal latestHalfLife = (BigDecimal) latestRow.get("half_life");
        BigDecimal latestConfidence = (BigDecimal) latestRow.get("confidence");
        BigDecimal latestPriority = jdbcTemplate.queryForObject(
                "SELECT CAST(result_data->>'$.reviewPriority' AS DECIMAL(8,6)) "
                        + "FROM algorithm_result WHERE user_word_id = ? "
                        + "AND algorithm_version_id = ? AND ability_type = 'WORD_RECALL' "
                        + "AND result_data->>'$.eligibleAttemptCount' = '2'",
                BigDecimal.class,
                appleUserWordId,
                ADAPTIVE_ID
        );
        assertTrue(latestHalfLife.compareTo(firstHalfLife) < 0);
        assertTrue(latestConfidence.compareTo(firstConfidence) > 0);
        assertTrue(latestPriority.compareTo(firstPriority) > 0);
    }

    private String appleUserWordId() {
        return new JdbcTemplate(dataSource).queryForObject(
                "SELECT id FROM user_word WHERE user_id = ? AND word_id = ?",
                String.class,
                LOCAL_USER_ID,
                APPLE_WORD_ID
        );
    }

    private SessionContext startFirstSession() throws Exception {
        HttpResponse<String> response = postEmpty("/api/v1/learning/first-session");
        assertEquals(200, response.statusCode(), response.body());
        return new SessionContext(
                extractDataId(response.body()),
                extractCurrentRunId(response.body())
        );
    }

    private HttpResponse<String> startAndSubmit(
            SessionContext context,
            String questionId,
            String answerJson,
            String idempotencyKey
    ) throws Exception {
        String startBody = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId() + "\"}";
        HttpResponse<String> started = post(
                "/api/v1/questions/" + questionId + "/start",
                startBody
        );
        assertEquals(200, started.statusCode(), started.body());
        String submitBody = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId()
                + "\",\"answer\":" + answerJson
                + ",\"activeDurationMs\":1000"
                + ",\"idempotencyKey\":\"" + idempotencyKey + "\"}";
        return post("/api/v1/questions/" + questionId + "/submit", submitBody);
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

    private record SessionContext(String sessionId, String sessionRunId) {
    }
}
