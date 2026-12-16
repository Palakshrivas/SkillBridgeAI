package com.skillbridge.integration.ai;

/**
 * Result of an AI invocation. {@code demo == true} means no live LLM answered —
 * the content was produced by the local, deterministic SkillBridge demo engine and must be labelled as such.
 */
public record AiResult(String content, boolean demo, String model, String notice) {
}
