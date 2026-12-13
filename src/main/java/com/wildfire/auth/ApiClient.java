package com.wildfire.auth;

import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Component
public class ApiClient {

    public static final class ApiResponse {
        private final int statusCode;
        private final String body;

        public ApiResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }
        public int statusCode() { return statusCode; }
        public String body() { return body; }
        public boolean is2xx() { return statusCode >= 200 && statusCode < 300; }
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ClientSession clientSession;
    private final String baseUrl;

    public ApiClient(ObjectMapper objectMapper,
                     ClientSession clientSession,
                     @Value("${app.client.api-base-url:http://localhost:8080}") String baseUrl) {
        this.objectMapper = objectMapper;
        this.clientSession = clientSession;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public ApiResponse postJson(String path, Object payload, boolean includeAuth) throws IOException, InterruptedException {
        String json = objectMapper.writeValueAsString(payload);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        addAuth(builder, includeAuth);
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new ApiResponse(response.statusCode(), response.body());
    }

    public ApiResponse get(String path, boolean includeAuth) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET();
        addAuth(builder, includeAuth);
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new ApiResponse(response.statusCode(), response.body());
    }

    public ApiResponse postNoBody(String path, boolean includeAuth) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody());
        addAuth(builder, includeAuth);
        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new ApiResponse(response.statusCode(), response.body());
    }

    public <T> T readValue(String body, Class<T> type) throws IOException {
        return objectMapper.readValue(body, type);
    }

    @SuppressWarnings("unchecked")
    public String extractMessage(String body) {
        if (body == null || body.isBlank()) return "Request failed.";
        try {
            Map<String, Object> map = objectMapper.readValue(body, Map.class);
            Object msg = map.get("message");
            if (msg instanceof String s && !s.isBlank()) return s;
        } catch (Exception ignored) {
            // not JSON
        }
        return "Request failed.";
    }

    private void addAuth(HttpRequest.Builder builder, boolean includeAuth) {
        if (includeAuth && clientSession.isAuthenticated()) {
            builder.header("Authorization", "Bearer " + clientSession.getAccessToken());
        }
    }

    public String getBaseUrl() { return baseUrl; }
}

