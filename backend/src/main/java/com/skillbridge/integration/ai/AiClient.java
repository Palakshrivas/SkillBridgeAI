package com.skillbridge.integration.ai;

import java.util.List;

public interface AiClient {

    /** True only when an API key is configured and the provider endpoint is usable. */
    boolean isConfigured();

    String modelName();

    String providerName();

    AiResult complete(String systemPrompt, List<AiChatMessage> messages, double temperature, int maxTokens);
}
