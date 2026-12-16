package com.skillbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class CodeReviewDtos {

    private CodeReviewDtos() {
    }

    public record CodeReviewRequest(
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @NotBlank(message = "Language is required") String language,
            @NotBlank(message = "Code is required") @Size(max = 40000, message = "Code is too long") String code,
            @Size(max = 2000) String context) {
    }

    /** source: STATIC_ANALYSIS (deterministic rule engine) or AI (live LLM suggestion). */
    public record FindingDto(
            String source,
            String severity,
            String category,
            int line,
            String message,
            String suggestion) {
    }

    public record CodeReviewResponse(
            Long id,
            String title,
            String language,
            String sourceCode,
            double correctnessScore,
            double readabilityScore,
            double namingScore,
            double errorHandlingScore,
            double structureScore,
            double performanceScore,
            double securityScore,
            double overallScore,
            String summary,
            List<FindingDto> findings,
            List<String> strengths,
            List<String> recommendations,
            String automatedTestStatus,
            String automatedTestDetails,
            boolean aiGenerated,
            boolean demo,
            String notice,
            Instant createdAt) {
    }

    public record CodeReviewSummary(
            Long id,
            String title,
            String language,
            double overallScore,
            boolean aiGenerated,
            boolean demo,
            Instant createdAt) {
    }
}
