package com.skillbridge.integration.ai;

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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Provider-agnostic client for any OpenAI-compatible Chat Completions endpoint
 * (OpenAI, Groq, Together, OpenRouter, Ollama /v1, LM Studio...).
 * Uses Spring's RestClient; configure via AI_BASE_URL / AI_MODEL / AI_API_KEY.
 */
@Component
public class OpenAiCompatibleAiClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleAiClient.class);

    private final AppProperties properties;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestClient restClient;

    public OpenAiCompatibleAiClient(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = Math.max(5, properties.getAi().getTimeoutSeconds());
        factory.setConnectTimeout(Duration.ofSeconds(Math.min(timeout, 15)));
        factory.setReadTimeout(Duration.ofSeconds(timeout));
        String baseUrl = properties.getAi().getBaseUrl() == null ? "" : properties.getAi().getBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        this.restClient = RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
    }

    @Override
    public boolean isConfigured() {
        String key = properties.getAi().getApiKey();
        return key != null && !key.isBlank() && properties.getAi().getBaseUrl() != null && !properties.getAi().getBaseUrl().isBlank();
    }

    @Override
    public String modelName() {
        return properties.getAi().getModel();
    }

    @Override
    public String providerName() {
        return properties.getAi().getProvider();
    }

    @Override
    public AiResult complete(String systemPrompt, List<AiChatMessage> messages, double temperature, int maxTokens) {
        if (!isConfigured()) {
            throw new IllegalStateException("AI provider is not configured");
        }
        List<Map<String, String>> payloadMessages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            payloadMessages.add(Map.of("role", "system", "content", systemPrompt));
        }
        for (AiChatMessage message : messages) {
            payloadMessages.add(Map.of("role", message.role(), "content", message.content()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", modelName());
        body.put("messages", payloadMessages);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);

        try {
            String raw = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + properties.getAi().getApiKey())
                    .body(body)
                    .retrieve()
                    .body(String.class);
            JsonNode root = mapper.readTree(raw == null ? "{}" : raw);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.isNull()) {
                throw new IllegalStateException("AI provider returned no content");
            }
            String model = root.path("model").asText(modelName());
            return new AiResult(contentNode.asText(), false, model, null);
        } catch (Exception e) {
            log.warn("AI provider call failed: {}", e.getMessage());
            throw new IllegalStateException("AI provider call failed: " + e.getMessage(), e);
        }
    }
}
