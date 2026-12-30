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
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AlgorithmApiIntegrationTest {

    private static final String LOCAL_USER_ID = "11111111-1111-4111-8111-111111111111";
    private static final String APPLE_WORD_ID = "00000000-0000-4000-8000-000000000001";
    private static final String APPLE_MC_ID = "00000000-0000-4000-8000-000000004001";
    private static final String BASELINE_ID = "00000000-0000-4000-8000-000000008001";
    private static final String CONSERVATIVE_ID = "00000000-0000-4000-8000-000000008002";
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-999999999999";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanAlgorithmState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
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
                BASELINE_ID
        );
    }

    @Test
    void listsAlgorithmsAndReportsCurrentVersion() throws Exception {
        HttpResponse<String> list = get("/api/v1/algorithms");
        assertEquals(200, list.statusCode(), list.body());
        assertTrue(list.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(list.body().contains("\"algorithmName\":\"conservative\""));
        assertTrue(list.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(list.body().contains("\"status\":\"INACTIVE\""));
        assertTrue(list.body().contains("\"current\":true"));

        HttpResponse<String> current = get("/api/v1/algorithms/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"id\":\"" + BASELINE_ID + "\""));
        assertTrue(current.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(current.body().contains("\"current\":true"));
    }

    @Test
    void recalculatesSingleUserWordAndQueriesResults() throws Exception {
        startFirstSession();
        String appleUserWordId = appleUserWordId();

        HttpResponse<String> recalculated = post(
                "/api/v1/algorithms/recalculate",
                "{\"userWordId\":\"" + appleUserWordId + "\"}"
        );
        assertEquals(200, recalculated.statusCode(), recalculated.body());
        assertTrue(recalculated.body().contains("\"algorithmVersionId\":\"" + BASELINE_ID + "\""));
        assertTrue(recalculated.body().contains("\"userWordCount\":1"));
        assertTrue(recalculated.body().contains("\"abilityCount\":7"));
        assertTrue(recalculated.body().contains("\"resultCount\":7"));
        assertTrue(recalculated.body().contains("\"algorithmActive\":true"));

        HttpResponse<String> results = get(
                "/api/v1/algorithms/results?userWordId=" + appleUserWordId
        );
        assertEquals(200, results.statusCode(), results.body());
        assertTrue(results.body().contains("\"totalElements\":7"));
        assertTrue(results.body().contains("\"wordSpelling\":\"apple\""));
        assertTrue(results.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(results.body().contains("\"current\":true"));
    }

    @Test
    void recalculatesComparesAndPreservesResultsAcrossSwitches() throws Exception {
        SessionContext context = startFirstSession();
        String appleUserWordId = appleUserWordId();
        HttpResponse<String> submit = startAndSubmit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                "algorithm-answer-1"
        );
        assertEquals(200, submit.statusCode(), submit.body());

        HttpResponse<String> baselineRecalculate =
                postEmpty("/api/v1/algorithms/recalculate");
        assertEquals(200, baselineRecalculate.statusCode(), baselineRecalculate.body());
        assertTrue(baselineRecalculate.body().contains("\"algorithmVersionId\":\"" + BASELINE_ID + "\""));
        assertTrue(baselineRecalculate.body().contains("\"userWordCount\":10"));
        assertTrue(baselineRecalculate.body().contains("\"abilityCount\":7"));
        assertTrue(baselineRecalculate.body().contains("\"resultCount\":70"));
        assertTrue(baselineRecalculate.body().contains("\"algorithmActive\":true"));

        HttpResponse<String> baselineApple = get(
                "/api/v1/algorithms/results?algorithmVersionId=" + BASELINE_ID
                        + "&userWordId=" + appleUserWordId
                        + "&abilityType=WORD_RECALL"
        );
        assertEquals(200, baselineApple.statusCode(), baselineApple.body());
        assertTrue(baselineApple.body().contains("\"totalElements\":1"));
        assertTrue(baselineApple.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(baselineApple.body().contains("\"current\":true"));

        Map<String, Object> baselineRow = new JdbcTemplate(dataSource).queryForMap(
                "SELECT predicted_retention, half_life, confidence FROM algorithm_result "
                        + "WHERE user_word_id = ? AND algorithm_version_id = ? "
                        + "AND ability_type = 'WORD_RECALL'",
                appleUserWordId,
                BASELINE_ID
        );
        assertTrue(((BigDecimal) baselineRow.get("predicted_retention"))
                .compareTo(new BigDecimal("0.9")) > 0);
        assertEquals(0, ((BigDecimal) baselineRow.get("half_life"))
                .compareTo(new BigDecimal("36.0000")));
        assertEquals(0, ((BigDecimal) baselineRow.get("confidence"))
                .compareTo(new BigDecimal("0.200000")));

        HttpResponse<String> activated = postEmpty(
                "/api/v1/algorithms/" + CONSERVATIVE_ID + "/activate"
        );
        assertEquals(200, activated.statusCode(), activated.body());
        assertTrue(activated.body().contains("\"algorithmName\":\"conservative\""));
        assertTrue(activated.body().contains("\"status\":\"ACTIVE\""));

        HttpResponse<String> current = get("/api/v1/algorithms/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"id\":\"" + CONSERVATIVE_ID + "\""));

        HttpResponse<String> conservativeRecalculate =
                postEmpty("/api/v1/algorithms/recalculate");
        assertEquals(200, conservativeRecalculate.statusCode(), conservativeRecalculate.body());
        assertTrue(conservativeRecalculate.body().contains("\"algorithmVersionId\":\"" + CONSERVATIVE_ID + "\""));
        assertTrue(conservativeRecalculate.body().contains("\"resultCount\":70"));
        assertTrue(conservativeRecalculate.body().contains("\"algorithmActive\":true"));

        Map<String, Object> conservativeRow = new JdbcTemplate(dataSource).queryForMap(
                "SELECT predicted_retention, half_life, confidence FROM algorithm_result "
                        + "WHERE user_word_id = ? AND algorithm_version_id = ? "
                        + "AND ability_type = 'WORD_RECALL'",
                appleUserWordId,
                CONSERVATIVE_ID
        );
        assertEquals(0, ((BigDecimal) conservativeRow.get("half_life"))
                .compareTo(new BigDecimal("18.0000")));
        assertEquals(0, ((BigDecimal) conservativeRow.get("confidence"))
                .compareTo(new BigDecimal("0.100000")));

        HttpResponse<String> baselineResultsAfterSwitch = get(
                "/api/v1/algorithms/results?algorithmVersionId=" + BASELINE_ID + "&size=100"
        );
        assertEquals(200, baselineResultsAfterSwitch.statusCode(), baselineResultsAfterSwitch.body());
        assertTrue(baselineResultsAfterSwitch.body().contains("\"totalElements\":70"));

        HttpResponse<String> compare = get(
                "/api/v1/algorithms/compare?versionA=" + BASELINE_ID
                        + "&versionB=" + CONSERVATIVE_ID
                        + "&abilityType=WORD_RECALL"
        );
        assertEquals(200, compare.statusCode(), compare.body());
        assertTrue(compare.body().contains("\"totalItems\":10"));
        assertTrue(compare.body().contains("\"wordSpelling\":\"apple\""));
        assertTrue(compare.body().contains("\"resultA\":{"));
        assertTrue(compare.body().contains("\"resultB\":{"));
        assertTrue(compare.body().contains("\"halfLifeDelta\":18.0000"));
        assertTrue(compare.body().contains("\"confidenceDelta\":0.100000"));

        HttpResponse<String> reactivated = postEmpty(
                "/api/v1/algorithms/" + BASELINE_ID + "/activate"
        );
        assertEquals(200, reactivated.statusCode(), reactivated.body());
        assertTrue(reactivated.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(reactivated.body().contains("\"status\":\"ACTIVE\""));

        HttpResponse<String> baselineAppleAfter = get(
                "/api/v1/algorithms/results?algorithmVersionId=" + BASELINE_ID
                        + "&userWordId=" + appleUserWordId
                        + "&abilityType=WORD_RECALL"
        );
        assertEquals(200, baselineAppleAfter.statusCode(), baselineAppleAfter.body());
        assertTrue(baselineAppleAfter.body().contains("\"current\":true"));
    }

    @Test
    void rejectsUnknownAlgorithmVersion() throws Exception {
        HttpResponse<String> activate = postEmpty(
                "/api/v1/algorithms/" + UNKNOWN_ID + "/activate"
        );
        assertEquals(404, activate.statusCode(), activate.body());
        assertTrue(activate.body().contains("\"code\":\"ALGORITHM_NOT_FOUND\""));

        HttpResponse<String> recalculate = post(
                "/api/v1/algorithms/recalculate",
                "{\"algorithmVersionId\":\"" + UNKNOWN_ID + "\"}"
        );
        assertEquals(404, recalculate.statusCode(), recalculate.body());
        assertTrue(recalculate.body().contains("\"code\":\"ALGORITHM_NOT_FOUND\""));

        HttpResponse<String> compare = get(
                "/api/v1/algorithms/compare?versionA=" + BASELINE_ID
                        + "&versionB=" + UNKNOWN_ID
        );
        assertEquals(404, compare.statusCode(), compare.body());
        assertTrue(compare.body().contains("\"code\":\"ALGORITHM_NOT_FOUND\""));

        HttpResponse<String> current = get("/api/v1/algorithms/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"id\":\"" + BASELINE_ID + "\""));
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

    private static String extractByPattern(String body, String pattern, String fieldName) {
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        assertTrue(matcher.find(), fieldName + " not found in response: " + body);
        return matcher.group(1);
    }

    private record SessionContext(String sessionId, String sessionRunId) {
    }
}
