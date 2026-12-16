package com.skillbridge.service.impl;

import com.skillbridge.dto.PlatformDtos;
import com.skillbridge.integration.ai.AiService;
import org.springframework.stereotype.Service;

/** Public, secret-free description of which integrations are live vs in demo mode. */
@Service
public class PlatformService {

    private final AiService aiService;
    private final CodeExecutionService codeExecutionService;

    public PlatformService(AiService aiService, CodeExecutionService codeExecutionService) {
        this.aiService = aiService;
        this.codeExecutionService = codeExecutionService;
    }

    public boolean aiLive() {
        return aiService.isLive();
    }

    public boolean judge0Configured() {
        return codeExecutionService.isConfigured();
    }

    public PlatformDtos.PlatformStatus status() {
        boolean aiLive = aiService.isLive();
        boolean judge0 = codeExecutionService.isConfigured();
        String aiMode = aiLive ? "LIVE" : "DEMO";
        String executionMode = judge0 ? "JUDGE0" : "STATIC_ONLY";
        String notice = (aiLive ? "AI provider configured (" + aiService.providerName() + " / " + aiService.modelName() + ")."
                : "DEMO MODE: No AI provider key is configured. AI Mentor, narrative feedback and project generation fall back to SkillBridge's deterministic demo engine and are clearly labelled.")
                + " "
                + (judge0 ? "Judge0 sandbox execution is enabled." : "DEMO MODE: Judge0 is not configured. Code is NOT executed; the Coding Lab performs static inspection only and does not award practical evidence.");
        return new PlatformDtos.PlatformStatus("SkillBridge AI", "1.0.0", aiLive, aiService.providerName(), aiService.modelName(),
                judge0, executionMode, aiMode, notice);
    }
}
