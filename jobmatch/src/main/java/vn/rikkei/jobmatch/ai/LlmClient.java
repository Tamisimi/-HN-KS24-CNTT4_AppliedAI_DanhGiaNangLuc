package vn.rikkei.jobmatch.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.rikkei.jobmatch.common.BusinessException;

@Component
public class LlmClient {

    private static final int MAX_RETRY_429_SECONDS = 3;

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper;

    public LlmClient(
            @Value("${llm.base-url}") String baseUrl,
            @Value("${llm.api-key:}") String apiKey,
            @Value("${llm.model}") String model,
            @Value("${llm.timeout-seconds:20}") int timeoutSeconds,
            ObjectMapper objectMapper) {
        this.baseUrl = baseUrl != null && baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = model;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.objectMapper = objectMapper;
    }

    public String getModel() {
        return model;
    }

    public String chatCompletion(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));

        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();

        HttpRequest request;
        try {
            String jsonBody = objectMapper.writeValueAsString(body);
            request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();
        } catch (Exception ex) {
            throw unavailable();
        }

        HttpResponse<String> response = sendWithRetryOn429(http, request);
        if (response.statusCode() != 200) {
            throw unavailable();
        }

        try {
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (!contentNode.isTextual()) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI_BAD_OUTPUT", "AI trả kết quả không hợp lệ");
            }
            return contentNode.asText();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "AI_BAD_OUTPUT", "AI trả kết quả không hợp lệ");
        }
    }

    private HttpResponse<String> sendWithRetryOn429(HttpClient http, HttpRequest request) {
        HttpResponse<String> response = sendOnce(http, request);
        if (response.statusCode() == 429) {
            long waitSeconds = parseRetryAfterSeconds(response);
            try {
                Thread.sleep(waitSeconds * 1000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw unavailable();
            }
            response = sendOnce(http, request);
        }
        return response;
    }

    private HttpResponse<String> sendOnce(HttpClient http, HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException ex) {
            throw unavailable();
        }
    }

    private long parseRetryAfterSeconds(HttpResponse<String> response) {
        return response.headers().firstValue("Retry-After")
                .map(String::trim)
                .map(v -> {
                    try {
                        long sec = Long.parseLong(v);
                        return Math.max(0L, Math.min(sec, MAX_RETRY_429_SECONDS));
                    } catch (NumberFormatException ex) {
                        return 1L;
                    }
                })
                .orElse(1L);
    }

    private BusinessException unavailable() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                "AI_UNAVAILABLE", "Dịch vụ AI tạm thời không phản hồi");
    }
}
