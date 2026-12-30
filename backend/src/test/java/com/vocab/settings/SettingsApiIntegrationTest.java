package com.vocab.settings;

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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SettingsApiIntegrationTest {

    private static final String LOCAL_USER_ID = "11111111-1111-4111-8111-111111111111";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanBefore() {
        cleanState();
    }

    @AfterEach
    void cleanAfter() {
        cleanState();
    }

    private void cleanState() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM user_setting");
        jdbcTemplate.update("DELETE FROM review_task");
        jdbcTemplate.update("DELETE FROM review_plan");
        jdbcTemplate.update("DELETE FROM memory_state");
        jdbcTemplate.update("DELETE FROM algorithm_result");
        jdbcTemplate.update("DELETE FROM question_attempt");
        jdbcTemplate.update("DELETE FROM learning_event");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM session_word");
        jdbcTemplate.update("DELETE FROM session_run");
        jdbcTemplate.update("DELETE FROM learning_session");
        jdbcTemplate.update("DELETE FROM user_word");
    }

    @Test
    void returnsDefaultsAndUpdatesSettings() throws Exception {
        HttpResponse<String> defaults = get("/api/v1/settings");
        assertEquals(200, defaults.statusCode(), defaults.body());
        assertTrue(defaults.body().contains("\"learningWordLimit\":10"));
        assertTrue(defaults.body().contains("\"reviewWordLimit\":10"));
        assertTrue(defaults.body().contains("\"reviewTaskLimit\":20"));
        assertTrue(defaults.body().contains("\"minWordLimit\":10"));
        assertTrue(defaults.body().contains("\"maxWordLimit\":50"));

        HttpResponse<String> updated = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":12,\"reviewWordLimit\":14,\"reviewTaskLimit\":24}"
        );
        assertEquals(200, updated.statusCode(), updated.body());
        assertTrue(updated.body().contains("\"learningWordLimit\":12"));
        assertTrue(updated.body().contains("\"reviewWordLimit\":14"));
        assertTrue(updated.body().contains("\"reviewTaskLimit\":24"));

        HttpResponse<String> reread = get("/api/v1/settings");
        assertEquals(200, reread.statusCode(), reread.body());
        assertTrue(reread.body().contains("\"learningWordLimit\":12"));
        assertTrue(reread.body().contains("\"reviewWordLimit\":14"));
        assertTrue(reread.body().contains("\"reviewTaskLimit\":24"));
    }

    @Test
    void rejectsSettingsOutsideTenToFifty() throws Exception {
        HttpResponse<String> tooSmall = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":9,\"reviewWordLimit\":14,\"reviewTaskLimit\":24}"
        );
        assertEquals(400, tooSmall.statusCode(), tooSmall.body());

        HttpResponse<String> tooLarge = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":12,\"reviewWordLimit\":51,\"reviewTaskLimit\":24}"
        );
        assertEquals(400, tooLarge.statusCode(), tooLarge.body());

        HttpResponse<String> missing = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":12,\"reviewWordLimit\":14}"
        );
        assertEquals(400, missing.statusCode(), missing.body());
    }

    @Test
    void firstLearningUsesConfiguredWordLimit() throws Exception {
        HttpResponse<String> updated = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":15,\"reviewWordLimit\":10,\"reviewTaskLimit\":20}"
        );
        assertEquals(200, updated.statusCode(), updated.body());

        HttpResponse<String> session = postEmpty("/api/v1/learning/first-session");
        assertEquals(200, session.statusCode(), session.body());
        assertTrue(session.body().contains("\"totalWords\":15"));
    }

    @Test
    void reviewSessionUsesConfiguredWordLimit() throws Exception {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        List<String> wordIds = jdbcTemplate.queryForList(
                "SELECT id FROM word WHERE status = 'ACTIVE' ORDER BY spelling LIMIT 20",
                String.class
        );
        assertEquals(20, wordIds.size());
        for (String wordId : wordIds) {
            jdbcTemplate.update(
                    """
                    INSERT INTO user_word
                        (id, user_id, word_id, learning_status, first_seen_at,
                         last_seen_at, created_at, updated_at)
                    VALUES (?, ?, ?, ?, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3),
                            UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))
                    """,
                    UUID.randomUUID().toString(),
                    LOCAL_USER_ID,
                    wordId,
                    "LEARNING"
            );
        }

        HttpResponse<String> updated = put(
                "/api/v1/settings",
                "{\"learningWordLimit\":10,\"reviewWordLimit\":12,\"reviewTaskLimit\":20}"
        );
        assertEquals(200, updated.statusCode(), updated.body());

        HttpResponse<String> session = postEmpty("/api/v1/learning/review-session");
        assertEquals(200, session.statusCode(), session.body());
        assertTrue(session.body().contains("\"totalWords\":12"));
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

    private HttpResponse<String> put(String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        )
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
