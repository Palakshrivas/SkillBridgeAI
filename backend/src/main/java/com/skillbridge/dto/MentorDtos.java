package com.skillbridge.dto;

import com.skillbridge.entity.enums.MentorMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class MentorDtos {

    private MentorDtos() {
    }

    public record ConversationSummary(
            Long id,
            String title,
            String mode,
            boolean demo,
            Instant lastMessageAt,
            Instant createdAt,
            int messageCount,
            String preview) {
    }

    public record MessageDto(
            Long id,
            String role,
            String content,
            boolean demo,
            Instant createdAt) {
    }

    public record ConversationDetail(
            Long id,
            String title,
            String mode,
            boolean demo,
            boolean liveAi,
            Instant createdAt,
            Instant updatedAt,
            List<MessageDto> messages) {
    }

    public record CreateConversationRequest(
            @NotNull(message = "Mode is required") MentorMode mode,
            @Size(max = 200) String title,
            @Size(max = 20000) String code,
            @Size(max = 30) String language,
            @Size(max = 2000) String topic) {
    }

    public record SendMessageRequest(
            @NotBlank(message = "Message is required") @Size(max = 10000, message = "Message is too long") String content,
            @Size(max = 30000) String code,
            @Size(max = 30) String language) {
    }

    public record MentorReply(
            Long conversationId,
            MessageDto userMessage,
            MessageDto assistantMessage,
            boolean demo,
            String notice,
            List<String> suggestedFollowUps) {
    }
}
