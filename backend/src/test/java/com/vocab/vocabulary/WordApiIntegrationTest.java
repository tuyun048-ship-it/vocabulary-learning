package com.vocab.vocabulary;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WordApiIntegrationTest {

    private static final String APPLE_ID = "00000000-0000-4000-8000-000000000001";
    private static final String BOOK_ID = "00000000-0000-4000-8000-000000000002";
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-999999999999";

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        ).GET().build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void wordListReturnsSeededWordAndPrimaryMeaning() throws Exception {
        HttpResponse<String> response = get("/api/v1/words?keyword=app");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"00000\""));
        assertTrue(response.body().contains("\"spelling\":\"apple\""));
        assertTrue(response.body().contains("\"primaryMeaningZh\":\"苹果\""));
        assertTrue(response.body().contains("\"totalElements\":1"));
        assertNotNull(response.headers().firstValue("X-Trace-Id").orElse(null));
    }

    @Test
    void wordDetailIncludesSensesExamplesAndForms() throws Exception {
        HttpResponse<String> response = get("/api/v1/words/" + BOOK_ID);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"spelling\":\"book\""));
        assertTrue(response.body().contains("\"meaningZh\":\"书；书本\""));
        assertTrue(response.body().contains("\"meaningZh\":\"预订\""));
        assertTrue(response.body().contains("\"sentenceEn\":\"This book is very interesting.\""));
        assertTrue(response.body().contains("\"form\":\"books\""));
    }

    @Test
    void subResourcesReturnWordData() throws Exception {
        HttpResponse<String> senses = get("/api/v1/words/" + APPLE_ID + "/senses");
        HttpResponse<String> examples = get("/api/v1/words/" + APPLE_ID + "/examples");
        HttpResponse<String> pronunciation = get("/api/v1/words/" + APPLE_ID + "/pronunciation");
        HttpResponse<String> images = get("/api/v1/words/" + APPLE_ID + "/image");

        assertEquals(200, senses.statusCode());
        assertTrue(senses.body().contains("\"meaningZh\":\"苹果\""));
        assertEquals(200, examples.statusCode());
        assertTrue(examples.body().contains("\"sentenceEn\":\"I eat an apple every day.\""));
        assertEquals(200, pronunciation.statusCode());
        assertTrue(pronunciation.body().contains("\"data\":[]"));
        assertEquals(200, images.statusCode());
        assertTrue(images.body().contains("\"data\":[]"));
    }

    @Test
    void unknownWordReturns404WithTraceId() throws Exception {
        HttpResponse<String> response = get("/api/v1/words/" + UNKNOWN_ID);

        assertEquals(404, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"WORD_NOT_FOUND\""));
        assertTrue(response.body().contains("\"message\":\"单词不存在\""));
        assertTrue(response.body().contains("\"traceId\":\""));
        assertTrue(response.headers().firstValue("X-Trace-Id").isPresent());
    }

    @Test
    void invalidPageSizeReturns400() throws Exception {
        HttpResponse<String> response = get("/api/v1/words?size=101");

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"COMMON_INVALID_PARAM\""));
        assertTrue(response.body().contains("\"traceId\":\""));
    }
}
