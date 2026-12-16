package com.skillbridge.dto;

public final class PlatformDtos {

    private PlatformDtos() {
    }

    public record PlatformStatus(
            String name,
            String version,
            boolean aiLive,
            String aiProvider,
            String aiModel,
            boolean judge0Configured,
            String executionMode,
            String aiMode,
            String notice) {
    }
}
