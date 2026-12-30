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
class LearningEventApiIntegrationTest {

    private static final String APPLE_ID = "00000000-0000-4000-8000-000000000001";
    private static final String BOOK_ID = "00000000-0000-4000-8000-000000000002";
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-999999999999";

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
    void recordsWordViewWithJsonDataAndSupportsQueryAndDetail() throws Exception {
        HttpResponse<String> recorded = postEvent(
                "WORD_VIEW",
                APPLE_ID,
                "{\"source\":\"test\",\"detail\":{\"accent\":\"UK\",\"count\":2}}"
        );

        assertEquals(200, recorded.statusCode(), recorded.body());
        assertTrue(recorded.body().contains("\"code\":\"00000\""));
        assertTrue(recorded.body().contains("\"eventType\":\"WORD_VIEW\""));
        assertTrue(recorded.body().contains("\"wordId\":\"" + APPLE_ID + "\""));
        assertTrue(recorded.body().contains("\"source\":\"test\""));
        assertTrue(recorded.body().contains("\"accent\":\"UK\""));
        assertTrue(recorded.body().contains("\"count\":2"));
        assertTrue(recorded.body().contains("\"validity\":\"VALID\""));
        assertTrue(
                Pattern.compile("\"occurredAt\":\"[^\"]+Z\"").matcher(recorded.body()).find(),
                "occurredAt should be a UTC ISO-8601 instant"
        );

        HttpResponse<String> query = get(
                "/api/v1/events?wordId=" + APPLE_ID + "&eventType=WORD_VIEW"
        );
        assertEquals(200, query.statusCode(), query.body());
        assertTrue(query.body().contains("\"totalElements\":1"));

        String eventId = extractDataId(recorded.body());
        HttpResponse<String> detail = get("/api/v1/events/" + eventId);
        assertEquals(200, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"id\":\"" + eventId + "\""));
        assertTrue(detail.body().contains("\"source\":\"test\""));

        HttpResponse<String> unknown = get("/api/v1/events/" + UNKNOWN_ID);
        assertEquals(404, unknown.statusCode(), unknown.body());
        assertTrue(unknown.body().contains("\"code\":\"COMMON_RESOURCE_NOT_FOUND\""));
    }

    @Test
    void recordsAudioImageHintAndReturnEvents() throws Exception {
        String[] types = {"AUDIO_PLAY", "IMAGE_VIEW", "HINT_VIEW", "WORD_RETURN"};

        for (String type : types) {
            HttpResponse<String> response = postEvent(
                    type,
                    APPLE_ID,
                    "{\"source\":\"test\"}"
            );
            assertEquals(200, response.statusCode(), response.body());
            assertTrue(response.body().contains("\"eventType\":\"" + type + "\""));
        }

        HttpResponse<String> query = get("/api/v1/events?wordId=" + APPLE_ID + "&size=100");
        assertEquals(200, query.statusCode(), query.body());
        assertTrue(query.body().contains("\"totalElements\":4"));
        assertTrue(query.body().contains("\"AUDIO_PLAY\""));
        assertTrue(query.body().contains("\"IMAGE_VIEW\""));
        assertTrue(query.body().contains("\"HINT_VIEW\""));
        assertTrue(query.body().contains("\"WORD_RETURN\""));
    }

    @Test
    void automaticallyRecordsSessionExitEventOnlyOnce() throws Exception {
        String sessionId = startFirstSession();
        String body = "{\"idempotencyKey\":\"exit-event-1\"}";

        HttpResponse<String> exited = post(
                "/api/v1/learning/sessions/" + sessionId + "/exit",
                body
        );
        assertEquals(200, exited.statusCode(), exited.body());

        HttpResponse<String> replay = post(
                "/api/v1/learning/sessions/" + sessionId + "/exit",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());

        HttpResponse<String> query = get(
                "/api/v1/events?sessionId=" + sessionId + "&eventType=SESSION_EXIT"
        );
        assertEquals(200, query.statusCode(), query.body());
        assertTrue(query.body().contains("\"totalElements\":1"));
        assertTrue(query.body().contains("\"wordId\":\"" + APPLE_ID + "\""));
        assertTrue(query.body().contains("\"source\":\"learning_session\""));
    }

    @Test
    void automaticallyRecordsSessionRestartEventOnlyOnce() throws Exception {
        String sessionId = startFirstSession();
        String body = "{\"idempotencyKey\":\"restart-event-1\",\"reason\":\"test\"}";

        HttpResponse<String> restarted = post(
                "/api/v1/learning/sessions/" + sessionId + "/restart",
                body
        );
        assertEquals(200, restarted.statusCode(), restarted.body());

        HttpResponse<String> replay = post(
                "/api/v1/learning/sessions/" + sessionId + "/restart",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());

        HttpResponse<String> query = get(
                "/api/v1/events?sessionId=" + sessionId + "&eventType=SESSION_RESTART"
        );
        assertEquals(200, query.statusCode(), query.body());
        assertTrue(query.body().contains("\"totalElements\":1"));
        assertTrue(query.body().contains("\"source\":\"learning_session\""));
        assertTrue(query.body().contains("\"reason\":\"test\""));
        assertTrue(query.body().contains("\"previousRunId\":\""));
    }

    @Test
    void automaticallyRecordsSessionCompleteEvent() throws Exception {
        String sessionId = startFirstSession();
        completeAllWords(sessionId);

        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + sessionId + "/complete",
                "{\"idempotencyKey\":\"complete-event-1\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());

        HttpResponse<String> query = get(
                "/api/v1/events?sessionId=" + sessionId + "&eventType=SESSION_COMPLETE"
        );
        assertEquals(200, query.statusCode(), query.body());
        assertTrue(query.body().contains("\"totalElements\":1"));
        assertTrue(query.body().contains("\"source\":\"learning_session\""));
    }

    @Test
    void queriesEventsWithFiltersAndPagination() throws Exception {
        HttpResponse<String> first = postEvent("WORD_VIEW", APPLE_ID, "{\"index\":1}");
        HttpResponse<String> second = postEvent("WORD_VIEW", BOOK_ID, "{\"index\":2}");
        HttpResponse<String> third = postEvent("AUDIO_PLAY", APPLE_ID, "{\"index\":3}");
        assertEquals(200, first.statusCode(), first.body());
        assertEquals(200, second.statusCode(), second.body());
        assertEquals(200, third.statusCode(), third.body());

        HttpResponse<String> page = get(
                "/api/v1/events?wordId=" + APPLE_ID + "&size=1&page=0"
        );
        assertEquals(200, page.statusCode(), page.body());
        assertTrue(page.body().contains("\"totalElements\":2"));
        assertTrue(page.body().contains("\"size\":1"));
        assertTrue(page.body().contains("\"totalPages\":2"));

        HttpResponse<String> typeFilter = get(
                "/api/v1/events?wordId=" + APPLE_ID + "&eventType=AUDIO_PLAY"
        );
        assertEquals(200, typeFilter.statusCode(), typeFilter.body());
        assertTrue(typeFilter.body().contains("\"totalElements\":1"));

        HttpResponse<String> wordFilter = get("/api/v1/events?wordId=" + BOOK_ID);
        assertEquals(200, wordFilter.statusCode(), wordFilter.body());
        assertTrue(wordFilter.body().contains("\"totalElements\":1"));

        HttpResponse<String> eventTypeFilter = get("/api/v1/events?eventType=WORD_VIEW");
        assertEquals(200, eventTypeFilter.statusCode(), eventTypeFilter.body());
        assertTrue(eventTypeFilter.body().contains("\"totalElements\":2"));
    }

    @Test
    void rejectsInvalidEventReferences() throws Exception {
        HttpResponse<String> missingWord = post(
                "/api/v1/events",
                "{\"eventType\":\"WORD_VIEW\"}"
        );
        assertEquals(400, missingWord.statusCode(), missingWord.body());
        assertTrue(missingWord.body().contains("\"code\":\"COMMON_INVALID_PARAM\""));

        HttpResponse<String> unknownWord = postEvent("WORD_VIEW", UNKNOWN_ID, "{}");
        assertEquals(404, unknownWord.statusCode(), unknownWord.body());
        assertTrue(unknownWord.body().contains("\"code\":\"WORD_NOT_FOUND\""));

        HttpResponse<String> missingSession = post(
                "/api/v1/events",
                "{\"eventType\":\"SESSION_EXIT\"}"
        );
        assertEquals(400, missingSession.statusCode(), missingSession.body());
        assertTrue(missingSession.body().contains("\"code\":\"COMMON_INVALID_PARAM\""));

        HttpResponse<String> unknownSession = post(
                "/api/v1/events",
                "{\"eventType\":\"SESSION_EXIT\",\"sessionId\":\"" + UNKNOWN_ID + "\"}"
        );
        assertEquals(404, unknownSession.statusCode(), unknownSession.body());
        assertTrue(unknownSession.body().contains("\"code\":\"LEARN_SESSION_NOT_FOUND\""));

        HttpResponse<String> invalidType = post(
                "/api/v1/events",
                "{\"eventType\":\"NOT_A_TYPE\",\"wordId\":\"" + APPLE_ID + "\"}"
        );
        assertEquals(400, invalidType.statusCode(), invalidType.body());
        assertTrue(invalidType.body().contains("\"code\":\"COMMON_INVALID_PARAM\""));
    }

    private HttpResponse<String> postEvent(
            String eventType,
            String wordId,
            String eventDataJson
    ) throws Exception {
        String body = "{\"eventType\":\"" + eventType + "\",\"wordId\":\"" + wordId
                + "\",\"eventData\":" + eventDataJson + "}";
        return post("/api/v1/events", body);
    }

    private String startFirstSession() throws Exception {
        HttpResponse<String> response = postEmpty("/api/v1/learning/first-session");
        assertEquals(200, response.statusCode(), response.body());
        return extractDataId(response.body());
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
        Matcher matcher = Pattern.compile("\"data\":\\{\"id\":\"([^\"]+)\"").matcher(body);
        assertTrue(matcher.find(), "data.id not found in response: " + body);
        return matcher.group(1);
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
}
