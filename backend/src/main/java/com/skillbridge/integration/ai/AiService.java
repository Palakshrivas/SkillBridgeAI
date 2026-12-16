package com.skillbridge.integration.ai;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Supplier;

/**
 * Facade over the configured LLM. When no key is configured (or the provider fails)
 * it falls back to a deterministic local demo response and ALWAYS marks it as demo,
 * so the UI can label it honestly.
 */
@Service
public class AiService {

    public static final String DEMO_NOTICE = "DEMO MODE — generated locally by SkillBridge's deterministic demo engine, not by a live LLM.";

    private final AiClient aiClient;

    public AiService(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    public boolean isLive() {
        return aiClient.isConfigured();
    }

    public String modelName() {
        return aiClient.modelName();
    }

    public String providerName() {
        return aiClient.providerName();
    }

    /**
     * @param demoFallback produces a clearly-labelled demo result when the LLM is unavailable.
     */
    public AiResult complete(String systemPrompt, List<AiChatMessage> messages, double temperature, int maxTokens,
                             Supplier<String> demoFallback) {
        if (aiClient.isConfigured()) {
            try {
                return aiClient.complete(systemPrompt, messages, temperature, maxTokens);
            } catch (Exception e) {
                String demo = demoFallback == null ? null : demoFallback.get();
                if (demo != null) {
                    return new AiResult(demo, true, "demo-engine",
                            DEMO_NOTICE + " The configured AI provider could not be reached (" + e.getMessage() + ").");
                }
                throw e;
            }
        }
        String demo = demoFallback == null ? "AI provider is not configured." : demoFallback.get();
        return new AiResult(demo, true, "demo-engine", DEMO_NOTICE);
    }
}
