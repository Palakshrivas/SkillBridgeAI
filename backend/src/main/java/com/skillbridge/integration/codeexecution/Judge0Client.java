package com.skillbridge.integration.codeexecution;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillbridge.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thin Judge0 REST client. Supports self-hosted Judge0 (JUDGE0_BASE_URL, optional JUDGE0_API_KEY as X-Auth-Token)
 * and the RapidAPI hosted Judge0 (JUDGE0_BASE_URL + JUDGE0_API_KEY + JUDGE0_API_HOST).
 * All credentials stay server-side. Never executes code locally.
 */
@Component
public class Judge0Client {

    private static final Logger log = LoggerFactory.getLogger(Judge0Client.class);

    private final AppProperties properties;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestClient restClient;

    public Judge0Client(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = Math.max(5, properties.getJudge0().getTimeoutSeconds());
        factory.setConnectTimeout(Duration.ofSeconds(Math.min(timeout, 10)));
        factory.setReadTimeout(Duration.ofSeconds(timeout + 10));
        String baseUrl = properties.getJudge0().getBaseUrl() == null ? "" : properties.getJudge0().getBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        this.restClient = RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
    }

    public boolean isConfigured() {
        String url = properties.getJudge0().getBaseUrl();
        return url != null && !url.isBlank();
    }

    public Judge0ExecutionResult execute(Judge0Language language, String sourceCode, String stdin, String expectedOutput) {
        if (!isConfigured()) {
            throw new IllegalStateException("Judge0 is not configured");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("language_id", language.judge0Id());
        body.put("source_code", sourceCode);
        if (stdin != null) {
            body.put("stdin", stdin);
        }
        if (expectedOutput != null) {
            body.put("expected_output", expectedOutput);
        }
        try {
            var spec = restClient.post()
                    .uri("/submissions?base64_encoded=false&wait=true")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body);
            String apiKey = properties.getJudge0().getApiKey();
            String apiHost = properties.getJudge0().getApiHost();
            if (apiHost != null && !apiHost.isBlank()) {
                // RapidAPI hosted Judge0
                spec = spec.header("X-RapidAPI-Key", apiKey == null ? "" : apiKey).header("X-RapidAPI-Host", apiHost);
            } else if (apiKey != null && !apiKey.isBlank()) {
                // Self-hosted Judge0 CE with AUTHN_TOKEN enabled
                spec = spec.header("X-Auth-Token", apiKey);
            }
            String raw = spec.retrieve().body(String.class);
            JsonNode root = mapper.readTree(raw == null ? "{}" : raw);
            return new Judge0ExecutionResult(
                    root.path("status").path("id").asInt(13),
                    root.path("status").path("description").asText("Unknown"),
                    root.path("stdout").isNull() ? null : root.path("stdout").asText(null),
                    root.path("stderr").isNull() ? null : root.path("stderr").asText(null),
                    root.path("compile_output").isNull() ? null : root.path("compile_output").asText(null),
                    root.path("time").isNull() || root.path("time").isMissingNode() ? null : root.path("time").asDouble(),
                    root.path("memory").isNull() || root.path("memory").isMissingNode() ? null : root.path("memory").asLong());
        } catch (Exception e) {
            log.warn("Judge0 execution failed: {}", e.getMessage());
            throw new IllegalStateException("Judge0 request failed: " + e.getMessage(), e);
        }
    }
}
