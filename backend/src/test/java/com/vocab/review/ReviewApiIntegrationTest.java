package com.vocab.review;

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
class ReviewApiIntegrationTest {

    private static final String APPLE_MC_ID = "00000000-0000-4000-8000-000000004001";
    private static final String ADAPTIVE_ID = "00000000-0000-4000-8000-000000009001";
    private static final String BASELINE_ID = "00000000-0000-4000-8000-000000008001";

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void cleanReviewState() {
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
    void automaticallyGeneratesReviewPlanAndTasksAfterSessionCompletion() throws Exception {
        String planId = completeSessionWithCorrectAppleAnswer("review-plan-auto");

        HttpResponse<String> current = get("/api/v1/reviews/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"id\":\"" + planId + "\""));
        assertTrue(current.body().contains("\"planType\":\"FIRST_LEARNING\""));
        assertTrue(current.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(current.body().contains("\"algorithmName\":\"adaptive\""));
        assertTrue(current.body().contains("\"taskCount\":1"));
        assertTrue(current.body().contains("\"pendingTaskCount\":1"));
        assertTrue(current.body().contains("\"completedTaskCount\":0"));
        assertTrue(current.body().contains("\"selectedCount\":1"));

        HttpResponse<String> detail = get("/api/v1/reviews/" + planId);
        assertEquals(200, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"taskCount\":1"));

        HttpResponse<String> tasks = get("/api/v1/reviews/" + planId + "/tasks");
        assertEquals(200, tasks.statusCode(), tasks.body());
        assertTrue(tasks.body().contains("\"wordSpelling\":\"apple\""));
        assertTrue(tasks.body().contains("\"abilityType\":\"WORD_RECALL\""));
        assertTrue(tasks.body().contains("\"status\":\"PENDING\""));
        assertTrue(tasks.body().contains("\"priority\":"));

        Map<String, Object> task = new JdbcTemplate(dataSource).queryForMap(
                "SELECT id, scheduled_at, priority, status FROM review_task WHERE plan_id = ?",
                planId
        );
        assertEquals("PENDING", task.get("status"));
        assertTrue(((BigDecimal) task.get("priority")).compareTo(BigDecimal.ZERO) > 0);
        assertTrue(task.get("scheduled_at") != null);

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM review_plan",
                Integer.class
        ));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM review_task",
                Integer.class
        ));
    }

    @Test
    void rebuildSupersedesOldPlanAndKeepsOldTasks() throws Exception {
        String oldPlanId = completeSessionWithCorrectAppleAnswer("review-rebuild");
        String oldTaskId = onlyTaskId(oldPlanId);

        HttpResponse<String> rebuilt = postEmpty("/api/v1/reviews/rebuild");
        assertEquals(200, rebuilt.statusCode(), rebuilt.body());
        assertTrue(rebuilt.body().contains("\"status\":\"ACTIVE\""));
        assertTrue(rebuilt.body().contains("\"planType\":\"FIRST_LEARNING\""));
        String newPlanId = extractDataId(rebuilt.body());
        assertTrue(!newPlanId.equals(oldPlanId));

        HttpResponse<String> current = get("/api/v1/reviews/current");
        assertEquals(200, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"id\":\"" + newPlanId + "\""));

        HttpResponse<String> oldPlan = get("/api/v1/reviews/" + oldPlanId);
        assertEquals(200, oldPlan.statusCode(), oldPlan.body());
        assertTrue(oldPlan.body().contains("\"status\":\"SUPERSEDED\""));

        HttpResponse<String> oldTasks = get("/api/v1/reviews/" + oldPlanId + "/tasks");
        assertEquals(200, oldTasks.statusCode(), oldTasks.body());
        assertTrue(oldTasks.body().contains("\"id\":\"" + oldTaskId + "\""));

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM review_plan",
                Integer.class
        ));
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM review_task",
                Integer.class
        ));
        assertEquals("SUPERSEDED", jdbcTemplate.queryForObject(
                "SELECT status FROM review_plan WHERE id = ?",
                String.class,
                oldPlanId
        ));
        assertEquals("ACTIVE", jdbcTemplate.queryForObject(
                "SELECT status FROM review_plan WHERE id = ?",
                String.class,
                newPlanId
        ));
    }

    @Test
    void completesReviewTaskIdempotently() throws Exception {
        String planId = completeSessionWithCorrectAppleAnswer("review-compare");
        String taskId = onlyTaskId(planId);

        String body = "{\"idempotencyKey\":\"review-task-complete-1\"}";
        HttpResponse<String> completed = post(
                "/api/v1/reviews/tasks/" + taskId + "/complete",
                body
        );
        assertEquals(200, completed.statusCode(), completed.body());
        assertTrue(completed.body().contains("\"id\":\"" + taskId + "\""));
        assertTrue(completed.body().contains("\"status\":\"COMPLETED\""));
        assertTrue(completed.body().contains("\"wordSpelling\":\"apple\""));

        HttpResponse<String> replay = post(
                "/api/v1/reviews/tasks/" + taskId + "/complete",
                body
        );
        assertEquals(200, replay.statusCode(), replay.body());
        assertTrue(replay.body().contains("\"status\":\"COMPLETED\""));

        HttpResponse<String> duplicate = post(
                "/api/v1/reviews/tasks/" + taskId + "/complete",
                "{\"idempotencyKey\":\"review-task-complete-2\"}"
        );
        assertEquals(409, duplicate.statusCode(), duplicate.body());
        assertTrue(duplicate.body().contains("\"code\":\"REVIEW_TASK_ALREADY_COMPLETED\""));

        HttpResponse<String> plan = get("/api/v1/reviews/" + planId);
        assertEquals(200, plan.statusCode(), plan.body());
        assertTrue(plan.body().contains("\"taskCount\":1"));
        assertTrue(plan.body().contains("\"pendingTaskCount\":0"));
        assertTrue(plan.body().contains("\"completedTaskCount\":1"));
        assertTrue(plan.body().contains("\"status\":\"ACTIVE\""));

        HttpResponse<String> tasks = get("/api/v1/reviews/" + planId + "/tasks");
        assertEquals(200, tasks.statusCode(), tasks.body());
        assertTrue(tasks.body().contains("\"status\":\"COMPLETED\""));
    }

    @Test
    void rejectsMissingReviewPlanAndTask() throws Exception {
        HttpResponse<String> current = get("/api/v1/reviews/current");
        assertEquals(404, current.statusCode(), current.body());
        assertTrue(current.body().contains("\"code\":\"REVIEW_PLAN_NOT_FOUND\""));

        HttpResponse<String> detail = get(
                "/api/v1/reviews/00000000-0000-4000-8000-999999999999"
        );
        assertEquals(404, detail.statusCode(), detail.body());
        assertTrue(detail.body().contains("\"code\":\"REVIEW_PLAN_NOT_FOUND\""));

        HttpResponse<String> tasks = get(
                "/api/v1/reviews/00000000-0000-4000-8000-999999999999/tasks"
        );
        assertEquals(404, tasks.statusCode(), tasks.body());
        assertTrue(tasks.body().contains("\"code\":\"REVIEW_PLAN_NOT_FOUND\""));

        HttpResponse<String> complete = post(
                "/api/v1/reviews/tasks/00000000-0000-4000-8000-999999999999/complete",
                "{\"idempotencyKey\":\"review-missing-task\"}"
        );
        assertEquals(404, complete.statusCode(), complete.body());
        assertTrue(complete.body().contains("\"code\":\"REVIEW_TASK_NOT_FOUND\""));
    }

    @Test
    void rebuildUsesCurrentAlgorithmVersion() throws Exception {
        completeSessionWithCorrectAppleAnswer("review-algorithm-switch");

        HttpResponse<String> activated = postEmpty(
                "/api/v1/algorithms/" + BASELINE_ID + "/activate"
        );
        assertEquals(200, activated.statusCode(), activated.body());

        HttpResponse<String> recalculated = postEmpty("/api/v1/algorithms/recalculate");
        assertEquals(200, recalculated.statusCode(), recalculated.body());

        HttpResponse<String> rebuilt = postEmpty("/api/v1/reviews/rebuild");
        assertEquals(200, rebuilt.statusCode(), rebuilt.body());
        assertTrue(rebuilt.body().contains("\"algorithmName\":\"baseline\""));
        assertTrue(rebuilt.body().contains("\"algorithmVersion\":\"1.0.0\""));
        assertTrue(rebuilt.body().contains("\"planType\":\"FIRST_LEARNING\""));
        assertTrue(rebuilt.body().contains("\"taskCount\":1"));
    }

    @Test
    void reviewAllowsOnlyOneImmediateRetry() throws Exception {
        completeSessionWithCorrectAppleAnswer("review-retry");
        HttpResponse<String> review = postEmpty("/api/v1/learning/review-session");
        assertEquals(200, review.statusCode(), review.body());
        SessionContext context = new SessionContext(
                extractDataId(review.body()),
                extractCurrentRunId(review.body())
        );

        HttpResponse<String> wrong = startAndSubmit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"book\"}",
                "review-wrong-first"
        );
        assertEquals(200, wrong.statusCode(), wrong.body());
        assertTrue(wrong.body().contains("\"retryAvailable\":true"));

        HttpResponse<String> retry = startQuestionRetry(context, APPLE_MC_ID);
        assertEquals(200, retry.statusCode(), retry.body());
        HttpResponse<String> retryWrong = startAndSubmit(
                context,
                APPLE_MC_ID,
                "{\"selectedOption\":\"book\"}",
                "review-wrong-retry"
        );
        assertEquals(200, retryWrong.statusCode(), retryWrong.body());
        assertTrue(retryWrong.body().contains("\"retryAvailable\":false"));

        HttpResponse<String> noMore = startQuestionRetry(context, APPLE_MC_ID);
        assertEquals(409, noMore.statusCode(), noMore.body());
        assertTrue(noMore.body().contains("\"code\":\"QUESTION_ALREADY_SUBMITTED\""));
    }

    private String completeSessionWithCorrectAppleAnswer(String prefix) throws Exception {
        SessionContext session = startFirstSession();
        HttpResponse<String> submit = startAndSubmit(
                session,
                APPLE_MC_ID,
                "{\"selectedOption\":\"apple\"}",
                prefix + "-answer"
        );
        assertEquals(200, submit.statusCode(), submit.body());
        completeAllWords(session.sessionId());
        HttpResponse<String> completed = post(
                "/api/v1/learning/sessions/" + session.sessionId() + "/complete",
                "{\"idempotencyKey\":\"" + prefix + "-complete\"}"
        );
        assertEquals(200, completed.statusCode(), completed.body());

        HttpResponse<String> current = get("/api/v1/reviews/current");
        assertEquals(200, current.statusCode(), current.body());
        return extractDataId(current.body());
    }

    private String onlyTaskId(String planId) {
        return new JdbcTemplate(dataSource).queryForObject(
                "SELECT id FROM review_task WHERE plan_id = ?",
                String.class,
                planId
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

    private HttpResponse<String> startQuestionRetry(
            SessionContext context,
            String questionId
    ) throws Exception {
        String startBody = "{\"sessionId\":\"" + context.sessionId()
                + "\",\"sessionRunId\":\"" + context.sessionRunId()
                + "\",\"retry\":true}";
        return post("/api/v1/questions/" + questionId + "/start", startBody);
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
